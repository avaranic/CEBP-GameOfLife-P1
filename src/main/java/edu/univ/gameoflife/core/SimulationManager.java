package edu.univ.gameoflife.core;

import edu.univ.gameoflife.config.SimulationConfig;
import edu.univ.gameoflife.model.Cell;
import edu.univ.gameoflife.model.CellType;
import edu.univ.gameoflife.model.Position;
import edu.univ.gameoflife.resources.Grid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class SimulationManager {
    private final Grid grid;
    private final StatsCollector stats = new StatsCollector();
    private final List<Cell> cells = new CopyOnWriteArrayList<>();
    private volatile boolean running = true;

    // Mating synchronization
    private final ReentrantLock mateLock = new ReentrantLock();
    private final Condition mateChanged = mateLock.newCondition();
    private Cell waitingSexual = null; // sexual cell currently waiting to mate

    private final int maxCells;

    public SimulationManager(Grid grid, int maxCells) {
        this.grid = grid;
        this.maxCells = maxCells;
    }

    public boolean isRunning() { return running; }
    public Grid grid() { return grid; }
    public StatsCollector getStats() { return stats; }
    public int currentPopulation() { return cells.size(); }

    /** Spawn initial population (random empty tiles) */
    public void spawnInitial(int asexualCount, int sexualCount) {
        for (int i = 0; i < asexualCount; i++) spawnCellAnywhere(CellType.ASEXUAL);
        for (int i = 0; i < sexualCount; i++) spawnCellAnywhere(CellType.SEXUAL);
    }

    public boolean spawnCellAnywhere(CellType type) {
        Position p = randomEmpty();
        return p != null && spawnCell(type, p);
    }

    /** Spawn child near the parent (for reproduction) */
    public boolean spawnChildNear(CellType type, Position near) {
        Position target = grid.findEmptyNeighbor(near);
        if (target == null) target = randomEmpty(); // fallback if no neighbor
        return target != null && spawnCell(type, target);
    }

    /** Core cell spawn method */
    public boolean spawnCell(CellType type, Position p) {
        if (!running || cells.size() >= maxCells) return false;
        Cell c = new Cell(type, this);
        boolean placed = grid.placeCell(c, p);
        if (!placed) return false;

        cells.add(c);
        stats.onSpawn(type == CellType.ASEXUAL);
        c.start();
        return true;
    }

    /** Random empty tile picker */
    private Position randomEmpty() {
        for (int i = 0; i < 200; i++) {
            int x = (int) (Math.random() * grid.width());
            int y = (int) (Math.random() * grid.height());
            Position p = new Position(x, y);
            if (grid.isTileEmpty(p)) return p;
        }
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Position p = new Position(x, y);
                if (grid.isTileEmpty(p)) return p;
            }
        }
        return null;
    }

    /** Notify manager when a cell dies */
    public void notifyDeath(Cell c, Position at) {
        grid.clearCell(at);
        cells.remove(c);
        stats.onDeath();
    }

    /**
     * Sexual mating logic:
     * - Mating only occurs if another sexual cell is adjacent.
     * - Both must be alive and running.
     */
    public boolean trySexualPairing(Cell requester, long waitMillis) throws InterruptedException {
        long nanos = waitMillis * 1_000_000L;
        mateLock.lock();
        try {
            if (!running) return false;

            if (waitingSexual == null) {
                waitingSexual = requester;
                while (waitingSexual == requester && nanos > 0 && running) {
                    nanos = mateChanged.awaitNanos(nanos);
                }
                return waitingSexual != requester; // true if mate paired
            } else if (waitingSexual != requester && areAdjacent(waitingSexual, requester)) {
                // Successful mating
                waitingSexual = null;
                mateChanged.signalAll();
                return true;
            } else {
                return false; // avoid mating if not neighbors
            }
        } finally {
            mateLock.unlock();
        }
    }

    /** Helper: check adjacency */
    private boolean areAdjacent(Cell a, Cell b) {
        return grid.neighbors(a.getPosition()).contains(b.getPosition());
    }

    /** Stop all simulation threads */
    public void stop() {
        running = false;
        for (Cell c : cells) {
            c.interrupt();
        }
    }
}
