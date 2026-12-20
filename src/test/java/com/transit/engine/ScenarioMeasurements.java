package com.transit.engine;

import com.transit.agent.CustomerView;
import com.transit.map.MapGenerator;
import com.transit.settings.Scenarios;
import java.util.List;
import java.util.Locale;

/** Mesure 10 heures simulées, sans interface, puis le rythme en mode ×16. */
public class ScenarioMeasurements {
    public static void main(String[] args) {
        for (String name : List.of("defaut", "gros-bus", "plus-de-bus", "sans-uber", "damier")) {
            var settings = Scenarios.load(name);
            var map = MapGenerator.generate(settings.city(), settings.seed());
            try (var simulation = new Simulation(map, settings)) {
                simulation.setSpeed(16);
                long start = System.nanoTime();
                for (int tick = 0; tick < 6000; tick++) {
                    simulation.tick();
                }
                var s = simulation.snapshot();
                var stats = s.stats();
                long bus = s.waiting().stream().filter(c -> c.mode() == CustomerView.Mode.BUS).count();
                long uber = s.waiting().size() - bus;
                double rate = 6000 / ((System.nanoTime() - start) / 1e9);
                System.out.printf(Locale.ROOT, "%s | %d | %d/%d | %d | %.2f | %.2f | %.2f | %.1f | %d | %d%n",
                        name, map.nodeCount(), bus, uber, stats.fullBuses(), stats.averageWaitMinutes(),
                        stats.averageTripMinutes(), stats.averageTripPriceCents() / 100, rate,
                        stats.delivered(), stats.abandoned());
            }
        }
    }
}
