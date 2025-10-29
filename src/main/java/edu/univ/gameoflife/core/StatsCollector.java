package edu.univ.gameoflife.core;

import java.util.concurrent.atomic.AtomicInteger;

public class StatsCollector {
    public final AtomicInteger alive = new AtomicInteger(0);
    public final AtomicInteger dead = new AtomicInteger(0);
    public final AtomicInteger births = new AtomicInteger(0);
    public final AtomicInteger asexualBirths = new AtomicInteger(0);
    public final AtomicInteger sexualBirths = new AtomicInteger(0);

    public void onSpawn(boolean isAsexual) {
        alive.incrementAndGet();
        births.incrementAndGet();
        if (isAsexual) asexualBirths.incrementAndGet();
        else sexualBirths.incrementAndGet();
    }

    public void onDeath() {
        alive.decrementAndGet();
        dead.incrementAndGet();
    }
}
