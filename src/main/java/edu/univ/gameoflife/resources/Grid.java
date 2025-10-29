package edu.univ.gameoflife.resources;

import edu.univ.gameoflife.model.Cell;
import edu.univ.gameoflife.model.Position;
import edu.univ.gameoflife.utils.RandomUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;


public class Grid {
    public static final class Tile {
        final ReentrantLock lock = new ReentrantLock();
        int food = 0;
        Cell occupant = null;
    }

    private final int w, h;
    private final Tile[][] tiles;

    public Grid(int w, int h) {
        this.w = w;
        this.h = h;
        this.tiles = new Tile[h][w];
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                tiles[r][c] = new Tile();
            }
        }
    }

    public int width() { return w; }
    public int height() { return h; }

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h;
    }

    public Tile tile(Position p) {
        return tiles[p.y][p.x];
    }

    /** Place a cell on an empty tile. */
    public boolean placeCell(Cell c, Position p) {
        Tile t = tile(p);
        t.lock.lock();
        try {
            if (t.occupant != null) return false;
            t.occupant = c;
            c.setPosition(p);
            return true;
        } finally {
            t.lock.unlock();
        }
    }

    /** Clear tile when cell dies. */
    public void clearCell(Position p) {
        Tile t = tile(p);
        t.lock.lock();
        try {
            t.occupant = null;
        } finally {
            t.lock.unlock();
        }
    }

    /** Attempt to move c from -> to. */
    public boolean tryMove(Cell c, Position from, Position to) {
        if (!inBounds(to.x, to.y)) return false;
        Tile a = tile(from);
        Tile b = tile(to);

        // Order locks to avoid deadlock
        Tile first = a == b ? a : (System.identityHashCode(a) < System.identityHashCode(b) ? a : b);
        Tile second = (first == a ? b : a);

        if (!first.lock.tryLock()) return false;
        try {
            if (!second.lock.tryLock()) return false;
            try {
                if (a.occupant != c) return false;
                if (b.occupant != null) return false;
                a.occupant = null;
                b.occupant = c;
                c.setPosition(to);
                return true;
            } finally {
                second.lock.unlock();
            }
        } finally {
            first.lock.unlock();
        }
    }

    /** Try to eat food at current tile. */
    public boolean tryEatAt(Position p) {
        Tile t = tile(p);
        t.lock.lock();
        try {
            if (t.food > 0) {
                t.food--;
                return true;
            }
            return false;
        } finally {
            t.lock.unlock();
        }
    }

    /** Add food to a tile. */
    public void addFoodAt(Position p, int n) {
        Tile t = tile(p);
        t.lock.lock();
        try {
            t.food += n;
        } finally {
            t.lock.unlock();
        }
    }

    /** Scatter food randomly across grid. */
    public int scatterFoodRandomly(int totalUnits) {
        for (int i = 0; i < totalUnits; i++) {
            int x = RandomUtil.randBetween(0, w - 1);
            int y = RandomUtil.randBetween(0, h - 1);
            Tile t = tiles[y][x];
            t.lock.lock();
            try {
                t.food++;
            } finally {
                t.lock.unlock();
            }
        }
        return totalUnits;
    }

    /** Get list of neighboring positions. */
    public List<Position> neighbors(Position p) {
        List<Position> list = new ArrayList<>();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) continue;
                int nx = p.x + dx, ny = p.y + dy;
                if (inBounds(nx, ny)) list.add(new Position(nx, ny));
            }
        }
        return list;
    }

    /** Find adjacent empty tile. */
    public Position findEmptyNeighbor(Position p) {
        for (Position n : neighbors(p)) {
            if (isTileEmpty(n)) return n;
        }
        return null;
    }

    /** Check if tile is empty. */
    public boolean isTileEmpty(Position p) {
        Tile t = tile(p);
        t.lock.lock();
        try {
            return t.occupant == null;
        } finally {
            t.lock.unlock();
        }
    }

    /** Total food count. */
    public int totalFood() {
        int sum = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Tile t = tiles[y][x];
                t.lock.lock();
                try { sum += t.food; } finally { t.lock.unlock(); }
            }
        }
        return sum;
    }

    /** Render ASCII map. */
    public String[] renderMiniMap() {
        String[] lines = new String[h];
        for (int y = 0; y < h; y++) {
            StringBuilder sb = new StringBuilder(w);
            for (int x = 0; x < w; x++) {
                Tile t = tiles[y][x];
                t.lock.lock();
                try {
                    if (t.occupant != null) {
                        sb.append(t.occupant.isSexual() ? 'S' : 'A');
                    } else if (t.food > 0) {
                        sb.append('.');
                    } else {
                        sb.append(' ');
                    }
                } finally {
                    t.lock.unlock();
                }
            }
            lines[y] = sb.toString();
        }
        return lines;
    }
}
