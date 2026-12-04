package com.transit.engine;

import com.transit.graph.ShortestPath;
import com.transit.map.MapGenerator;
import com.transit.model.CityMap;
import com.transit.settings.Scenarios;
import com.transit.settings.Settings;
import com.transit.trip.Roads;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.ToIntBiFunction;

/** Expériences reproductibles du rapport, à lancer après la compilation des tests. */
public final class DevelopmentMeasurements {

    private record Endpoints(int from, int to) {
    }

    private DevelopmentMeasurements() {
    }

    public static void main(String[] args) throws InterruptedException {
        measureRoutes();
        measureStressTest();
        compareCities();
    }

    private static void measureRoutes() {
        Settings settings = Settings.defaults();
        CityMap map = MapGenerator.generate(settings.city(), settings.seed());
        Random random = new Random(14);
        List<Endpoints> pairs = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            pairs.add(new Endpoints(random.nextInt(map.nodeCount()), random.nextInt(map.nodeCount())));
        }
        ToIntBiFunction<Integer, Integer> bfs = (from, to) -> Roads.bfsRoute(map, from, to).size();
        ToIntBiFunction<Integer, Integer> dijkstra = (from, to) -> ShortestPath.find(List.of(from),
                node -> node.intValue() == to.intValue(), node -> {
                    var steps = new ArrayList<ShortestPath.Step<Integer>>();
                    for (int next : map.neighbors(node)) {
                        steps.add(new ShortestPath.Step<>(next, 1));
                    }
                    return steps;
                }).orElseThrow().nodes().size();
        for (int i = 0; i < 3; i++) {
            timeRoutes(pairs, bfs);
            timeRoutes(pairs, dijkstra);
        }
        double[] bfsTimes = new double[5];
        double[] dijkstraTimes = new double[5];
        for (int i = 0; i < bfsTimes.length; i++) {
            bfsTimes[i] = timeRoutes(pairs, bfs);
            dijkstraTimes[i] = timeRoutes(pairs, dijkstra);
        }
        Arrays.sort(bfsTimes);
        Arrays.sort(dijkstraTimes);
        System.out.printf("Q14, 1000 routes (médiane): BFS %.2f ms, Dijkstra %.2f ms%n",
                bfsTimes[2], dijkstraTimes[2]);
    }

    private static double timeRoutes(List<Endpoints> pairs, ToIntBiFunction<Integer, Integer> route) {
        long start = System.nanoTime();
        int total = 0;
        for (Endpoints pair : pairs) {
            total += route.applyAsInt(pair.from(), pair.to());
        }
        double milliseconds = (System.nanoTime() - start) / 1_000_000.0;
        if (total < pairs.size()) {
            throw new IllegalStateException("Les routes doivent contenir au moins le départ");
        }
        return milliseconds;
    }

    private static void measureStressTest() throws InterruptedException {
        Settings base = Scenarios.load("stress-test");
        CityMap map = MapGenerator.generate(base.city(), base.seed());
        for (int count : List.of(1, 2, 4, 8)) {
            Settings settings = new Settings(base.seed(), base.city(), base.fleet(),
                    base.customers(), base.fares(), base.ticksPerSecond(), count);
            try (Simulation simulation = new Simulation(map, settings)) {
                simulation.setSpeed(16);
                Thread engine = simulation.start();
                try {
                    TimeUnit.SECONDS.sleep(3);
                    long first = simulation.snapshot().tick();
                    long start = System.nanoTime();
                    TimeUnit.SECONDS.sleep(5);
                    double elapsed = (System.nanoTime() - start) / 1_000_000_000.0;
                    System.out.printf("Q13, %d travailleurs: %.1f ticks/s%n", count,
                            (simulation.snapshot().tick() - first) / elapsed);
                } finally {
                    engine.interrupt();
                    engine.join();
                }
            }
        }
    }

    private static void compareCities() {
        for (String scenario : List.of("defaut", "damier")) {
            Settings settings = Scenarios.load(scenario);
            CityMap map = MapGenerator.generate(settings.city(), settings.seed());
            try (Simulation simulation = new Simulation(map, settings)) {
                for (int tick = 0; tick < 10_000; tick++) {
                    simulation.tick();
                }
                Snapshot.Stats stats = simulation.snapshot().stats();
                System.out.printf("Q15, %s: %d nœuds, %d arrivées, trajet %.2f min, attente %.2f min%n",
                        scenario, map.nodeCount(), stats.delivered(),
                        stats.averageTripMinutes(), stats.averageWaitMinutes());
            }
        }
    }
}
