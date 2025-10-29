package edu.univ.gameoflife.config;

public class SimulationConfig {
    // Timing
    public static final long T_FULL_MS = 2000;        // time a meal keeps a cell full
    public static final long T_STARVE_MS = 3000;      // time budget to find next meal when hungry
    public static final int EAT_TO_REPRODUCE = 10;

    // Grid
    public static final int GRID_WIDTH = 20;
    public static final int GRID_HEIGHT = 12;
    public static final long MOVE_INTERVAL_MS = 120;  // step rate when roaming hungry/full
    public static final boolean PRINT_MINIMAP = true; // console monitor mini-map

    // Food
    public static final int INITIAL_FOOD = 80;        // total food scattered at start
    public static final int FOOD_ADD_AMOUNT = 6;      // added per tick, scattered
    public static final long FOOD_ADD_INTERVAL_MS = 4000;
    public static final int FOOD_DROP_ON_DEATH_MIN = 1;
    public static final int FOOD_DROP_ON_DEATH_MAX = 5;

    // Population
    public static final int INITIAL_ASEXUAL = 3;
    public static final int INITIAL_SEXUAL = 3;
    public static final int MAX_CELLS = 500;

    // Mating
    public static final long MATE_WAIT_MS = 1500;     // how long a sexual cell waits after 10th meal
}
