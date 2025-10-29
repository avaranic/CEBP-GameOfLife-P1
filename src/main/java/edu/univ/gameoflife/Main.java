package edu.univ.gameoflife;

import edu.univ.gameoflife.config.SimulationConfig;
import edu.univ.gameoflife.core.ConsoleMonitor;
import edu.univ.gameoflife.core.SimulationManager;
import edu.univ.gameoflife.resources.Grid;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Starting Game of Life Simulation ===");

        Grid grid = new Grid(SimulationConfig.GRID_WIDTH, SimulationConfig.GRID_HEIGHT);
        grid.scatterFoodRandomly(SimulationConfig.INITIAL_FOOD);

        SimulationManager manager = new SimulationManager(grid, SimulationConfig.MAX_CELLS);
        manager.spawnInitial(SimulationConfig.INITIAL_ASEXUAL, SimulationConfig.INITIAL_SEXUAL);

        // Food spawner thread
        Thread foodSpawner = new Thread(() -> {
            try {
                while (manager.isRunning()) {
                    Thread.sleep(SimulationConfig.FOOD_ADD_INTERVAL_MS);
                    grid.scatterFoodRandomly(SimulationConfig.FOOD_ADD_AMOUNT);
                    System.out.println("[FoodSpawner] Scattered " + SimulationConfig.FOOD_ADD_AMOUNT + " food units");
                }
            } catch (InterruptedException ignored) {}
        }, "FoodSpawner");
        foodSpawner.setDaemon(true);
        foodSpawner.start();

        // Monitor thread
        ConsoleMonitor monitor = new ConsoleMonitor(manager, grid);
        monitor.start();

        // Shutdown hook for cleanup
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown requested; stopping simulation...");
            monitor.stopMonitor();
            manager.stop();
        }));

        // Keep main thread alive while simulation runs
        try {
            while (manager.isRunning()) {
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("=== Simulation Ended ===");
    }
}
