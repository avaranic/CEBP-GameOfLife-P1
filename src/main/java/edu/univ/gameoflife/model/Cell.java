package edu.univ.gameoflife.model;

import edu.univ.gameoflife.config.SimulationConfig;
import edu.univ.gameoflife.core.SimulationManager;
import edu.univ.gameoflife.resources.Grid;
import edu.univ.gameoflife.utils.RandomUtil;

public class Cell extends Thread {
    private final CellType type;
    private final SimulationManager manager;
    private Position pos; // guarded by grid tile locks
    private int meals = 0;
    private volatile boolean alive = true;

    public Cell(CellType type, SimulationManager mgr) {
        this.type = type;
        this.manager = mgr;
        setDaemon(true);
        setName("Cell-" + type);
    }

    public void setPosition(Position p) { this.pos = p; } // called by Grid when placed
    public Position getPosition() { return pos; }
    public boolean isSexual() { return type == CellType.SEXUAL; }

    @Override
    public void run() {
        try {
            while (alive && manager.isRunning()) {
                // --- HUNGRY PHASE: must eat within T_STARVE ---
                long deadline = System.currentTimeMillis() + SimulationConfig.T_STARVE_MS;
                boolean ate = false;
                while (System.currentTimeMillis() < deadline && manager.isRunning()) {
                    // Try eat at current tile
                    if (manager.grid().tryEatAt(pos)) {
                        ate = true;
                        meals++;
                        break;
                    }
                    // roam randomly
                    randomStep();
                    Thread.sleep(SimulationConfig.MOVE_INTERVAL_MS);
                }
                if (!ate) { die(); break; }

                // --- FULL PHASE: after eating, we're full for T_FULL_MS ---
                // Reproduce BEFORE becoming hungry again if meals >= EAT_TO_REPRODUCE
                if (meals >= SimulationConfig.EAT_TO_REPRODUCE) {
                    reproduce();
                    meals = 0; // reset after reproduction
                }

                // stay full
                sleepRespectingShutdown(SimulationConfig.T_FULL_MS);
                // loop falls through to hungry again
            }
        } catch (InterruptedException ie) {
            // Shutdown or forced exit: die "naturally" (drop food) to release tile
            die();
            Thread.currentThread().interrupt();
        }
    }

    private void reproduce() throws InterruptedException {
        Grid grid = manager.grid();
        switch (type) {
            case ASEXUAL: {
                // division → create ONE new hungry child; both will be hungry after this
                manager.spawnChildNear(CellType.ASEXUAL, pos);
                break;
            }
            case SEXUAL: {
                // wait for partner rendezvous
                boolean paired = manager.trySexualPairing(this, SimulationConfig.MATE_WAIT_MS);
                if (paired) {
                    // on success, produce a third hungry cell near current position
                    manager.spawnChildNear(CellType.SEXUAL, pos);
                }
                break;
            }
        }
        // becoming hungry happens naturally when the loop continues
    }

    /** Random walk: try a random neighbor; if blocked, maybe try another next tick. */
    private void randomStep() {
        Grid grid = manager.grid();
        int dx = RandomUtil.randBetween(-1, 1);
        int dy = RandomUtil.randBetween(-1, 1);
        if (dx == 0 && dy == 0) return;
        Position to = new Position(pos.x + dx, pos.y + dy);
        grid.tryMove(this, pos, to);
    }

    private void sleepRespectingShutdown(long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (manager.isRunning() && System.currentTimeMillis() < end) {
            long rem = end - System.currentTimeMillis();
            Thread.sleep(Math.min(100, Math.max(1, rem)));
        }
    }

    private void die() {
        if (!alive) return;
        alive = false;
        int drop = RandomUtil.randBetween(
                SimulationConfig.FOOD_DROP_ON_DEATH_MIN,
                SimulationConfig.FOOD_DROP_ON_DEATH_MAX);
        manager.grid().addFoodAt(pos, drop);
        manager.notifyDeath(this, pos);
    }
}
