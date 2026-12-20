package com.transit.engine;

import com.transit.agent.CustomerView;
import com.transit.graph.ShortestPath;
import com.transit.map.MapGenerator;
import com.transit.model.CityMap;
import com.transit.model.Time;
import com.transit.settings.Scenarios;
import com.transit.settings.Settings;
import com.transit.trip.Roads;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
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
        if (args.length == 1 && args[0].equals("q6")) {
            compareUberDispatch();
            return;
        }
        measureRoutes();
        measureStressTest();
        compareCities();
    }

    private static void compareUberDispatch() {
        Settings base = Scenarios.load("flotte-uber");
        CityMap map = MapGenerator.generate(base.city(), base.seed());
        int ticks = 10 * 60 * Time.TICKS_PER_SIM_MINUTE;
        int trials = 3;
        System.out.printf("Q6, flotte-uber : %d ticks, graine %d, %d Uber, %d threads%n",
                ticks, base.seed(), base.fleet().ubers(), base.workerThreads());

        for (int trial = 1; trial <= trials; trial++) {
            for (String strategy : List.of("nearest", "fifo")) {
                var fleet = new Settings.Fleet(base.fleet().busesPerLine(), base.fleet().busCapacity(),
                        base.fleet().ubers(), strategy);
                var settings = new Settings(base.seed(), base.city(), fleet, base.customers(),
                        base.fares(), base.ticksPerSecond(), base.workerThreads());
                try (var simulation = new Simulation(map, settings)) {
                    for (int tick = 0; tick < ticks; tick++) {
                        simulation.tick();
                    }
                    Snapshot snapshot = simulation.snapshot();
                    long oldestUberWait = snapshot.waiting().stream()
                            .filter(customer -> customer.mode() == CustomerView.Mode.UBER)
                            .mapToLong(customer -> snapshot.tick() - customer.waitingSinceTick())
                            .max().orElse(0);
                    System.out.printf(Locale.ROOT, "Essai %d, %s : moyenne %.2f min, max file Uber %.2f min%n",
                            trial, strategy, snapshot.stats().averageWaitMinutes(), Time.ticksToMinutes(oldestUberWait));
                }
            }
        }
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
