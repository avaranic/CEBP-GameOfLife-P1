package edu.univ.gameoflife.core;

import edu.univ.gameoflife.config.SimulationConfig;
import edu.univ.gameoflife.resources.Grid;

public class ConsoleMonitor {
    private final SimulationManager manager;
    private final Grid grid;
    private volatile boolean running = true;
    private final Thread t;

    public ConsoleMonitor(SimulationManager manager, Grid grid) {
        this.manager = manager;
        this.grid = grid;
        this.t = new Thread(this::loop, "ConsoleMonitor");
        this.t.setDaemon(true);
    }

    public void start() { t.start(); }
    public void stopMonitor() { running = false; t.interrupt(); }

    private void loop() {
        try {
            while (running) {
                Thread.sleep(2000);
                var s = manager.getStats();
                System.out.printf(
                    "=== Monitor === pop=%d alive=%d dead=%d births=%d (A:%d S:%d) food=%d%n",
                    manager.currentPopulation(), s.alive.get(), s.dead.get(), s.births.get(),
                    s.asexualBirths.get(), s.sexualBirths.get(), grid.totalFood()
                );
                if (SimulationConfig.PRINT_MINIMAP) {
                    for (String line : grid.renderMiniMap()) System.out.println(line);
                }
            }
        } catch (InterruptedException ignored) { }
    }
}
