package com.transit.engine;

import com.transit.agent.Bus;
import com.transit.agent.BusStops;
import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.agent.UberRequests;
import com.transit.metrics.Metrics;
import com.transit.model.BusLine;
import com.transit.model.CityMap;
import com.transit.model.Time;
import com.transit.settings.Settings;
import com.transit.trip.Fares;
import com.transit.trip.Ride;
import com.transit.trip.TripPlanner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.concurrent.locks.LockSupport;

/**
 * Le moteur de simulation : possède tous les agents et les fait avancer sur un thread dédié,
 * à un rythme fixe ({@code engine.ticksPerSecond} du scénario en ×1).
 *
 * <p>Chaque tick se déroule en quatre phases :
 * <ol>
 *   <li>les <b>bus</b> avancent, un par un, sur le thread du moteur ;</li>
 *   <li>les <b>Uber</b> agissent <b>en parallèle</b> : le moteur attribue les clients avant leur déplacement ;</li>
 *   <li>les <b>clients</b> réagissent <b>en parallèle</b> : montées et descentes se disputent les places
 *       des bus et les compteurs (races n° 1 et 3) ;</li>
 *   <li><b>bilan</b>, de retour sur le thread du moteur : les clients arrivés partent, de nouveaux
 *       apparaissent, et un {@link Snapshot} immuable est publié.</li>
 * </ol>
 *
 * <p>Les autres threads (l'EDT de Swing) ne font que lire le dernier snapshot et basculer les
 * commandes volatiles (vitesse, pause, heure de pointe).
 */
public final class Simulation implements Runnable, AutoCloseable {

    /** Si le moteur prend plus de retard que ça, il arrête d'essayer de rattraper. */
    private static final long MAX_LAG_NANOS = 250_000_000L;

    private final List<Bus> buses = new ArrayList<>();
    private final List<Uber> ubers = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final BusStops busStops = new BusStops();
    private final Metrics metrics = new Metrics();
    private final UberRequests uberRequests = new UberRequests();
    private record Abandonment(long deadline, Customer customer) { }
    private final PriorityQueue<Abandonment> abandonments =
            new PriorityQueue<>(Comparator.comparingLong(Abandonment::deadline));
    private final long patienceTicks;
    private final CustomerSpawner spawner;
    private final Dispatcher dispatcher;
    private final EventLog eventLog = new EventLog();
    private final int workerThreads;
    private final ExecutorService workers;

    private final int ticksPerSecond;
    private final long seed;
    private final Fares fares;
    private long tick;
    private int nextCustomerId;
    private volatile int speed = 1;
    private volatile boolean paused;
    private volatile Snapshot snapshot;

    public Simulation(CityMap map, Settings settings) {
        seed = settings.seed();
        Random random = new Random(seed);
        this.ticksPerSecond = settings.ticksPerSecond();
        this.fares = Fares.of(settings.fares());
        this.patienceTicks = (long) settings.customers().patienceMinutes() * Time.TICKS_PER_SIM_MINUTE;
        addBuses(map, settings.fleet());
        List<Integer> intersections = map.intersectionIds();
        for (int i = 1; i <= settings.fleet().ubers(); i++) {
            int start = intersections.get(random.nextInt(intersections.size()));
            ubers.add(new Uber("UBER-" + i, map, start, random));
        }
        TripPlanner planner = new TripPlanner(map, settings.customers().transferMinutes());
        spawner = new CustomerSpawner(map, planner, random, settings.customers());
        dispatcher = new Dispatcher(map, settings.fleet().uberDispatch());
        workerThreads = settings.workerThreads();
        workers = Executors.newFixedThreadPool(workerThreads,
                Thread.ofPlatform().daemon().name("simulation-worker-", 1).factory());
        publishSnapshot();
    }

    /** Les bus d'une ligne s'appellent 14A, 14B... et sont répartis également sur l'aller-retour. */
    private void addBuses(CityMap map, Settings.Fleet fleet) {
        for (BusLine line : map.busLines()) {
            for (int i = 0; i < fleet.busesPerLine(); i++) {
                String id = line.number() + String.valueOf((char) ('A' + i));
                buses.add(new Bus(id, line, map, fleet.busCapacity(), (double) i / fleet.busesPerLine()));
            }
        }
    }

    /** Démarre le moteur sur son propre thread (démon). */
    public Thread start() {
        Thread thread = new Thread(this, "simulation-engine");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    @Override
    public void run() {
        try {
            runLoop();
        } finally {
            close();
        }
    }

    private void runLoop() {
        long nextTick = System.nanoTime();
        while (!Thread.currentThread().isInterrupted()) {
            if (!paused) {
                try {
                    advanceTick();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            nextTick += tickPeriodNanos();
            long wait = nextTick - System.nanoTime();
            if (wait > 0) {
                LockSupport.parkNanos(wait);
            } else if (-wait > MAX_LAG_NANOS) {
                nextTick = System.nanoTime(); // trop de retard : on abandonne l'arriéré plutôt que de s'emballer
            }
        }
    }

    /** Fait avancer le monde d'un tick. Thread du moteur seulement (ou tests). */
    public void tick() {
        try {
            advanceTick();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Tick interrompu", e);
        }
    }

    private void advanceTick() throws InterruptedException {
        tick++;

        // 1. Bus (un par un)
        for (Bus bus : buses) {
            bus.update(tick);
        }
        busStops.refresh(buses);

        // FAIT Q12 : le moteur attribue les demandes avant la phase parallèle des Uber.
        uberRequests.refresh(customers);
        dispatcher.assign(ubers, uberRequests.open());
        runPhase(ubers, uber -> uber.update(tick));

        // FAIT Q13 : tous les clients descendent avant que les montées commencent.
        runPhase(customers, customer -> customer.getOffIfArrived(tick));
        runPhase(customers, customer -> customer.boardIfPossible(tick));

        // 4. Bilan (un par un)
        // TODO Q8 (FAIT) : la file ne traite que les échéances atteintes ; les clients réservés ou montés sont ignorés.
        while (!abandonments.isEmpty() && abandonments.peek().deadline() <= tick) {
            Abandonment due = abandonments.poll();
            if (due.customer().giveUp()) {
                metrics.recordAbandon();
            }
        }
        // FAIT Q11 : vider la file après les producteurs.
        eventLog.drain();
        customers.removeIf(c -> c.state() == Customer.State.ARRIVED || c.state() == Customer.State.GAVE_UP);
        for (List<Ride> trip : spawner.nextTrips()) {
            Customer customer = new Customer(nextCustomerId++, trip, tick, busStops, metrics, fares, eventLog);
            customers.add(customer);
            abandonments.add(new Abandonment(tick + patienceTicks, customer));
            metrics.recordSpawn();
        }
        publishSnapshot();
    }

    /** Répartit une phase en tranches équilibrées et attend tous les résultats. */
    private <T> void runPhase(List<T> agents, Consumer<T> update) throws InterruptedException {
        int slices = Math.min(workerThreads, agents.size());
        List<Callable<Void>> tasks = new ArrayList<>(slices);
        for (int slice = 0; slice < slices; slice++) {
            int start = (int) ((long) slice * agents.size() / slices);
            int end = (int) ((long) (slice + 1) * agents.size() / slices);
            List<T> batch = agents.subList(start, end);
            tasks.add(() -> {
                batch.forEach(update);
                return null;
            });
        }
        try {
            for (var result : workers.invokeAll(tasks)) {
                result.get();
            }
        } catch (ExecutionException e) {
            throw new IllegalStateException("Erreur pendant une phase de simulation", e.getCause());
        }
    }

    @Override
    public void close() {
        workers.shutdown();
    }

    private void publishSnapshot() {
        snapshot = Snapshot.capture(tick, buses, ubers, customers, metrics, eventLog.recent(), tickPeriodNanos());
    }

    private long tickPeriodNanos() {
        return 1_000_000_000L / ((long) ticksPerSecond * speed);
    }

    public long seed() {
        return seed;
    }

    public Snapshot snapshot() {
        return snapshot;
    }

    public Fares fares() {
        return fares;
    }

    /** Ticks par seconde en ×1. */
    public int ticksPerSecond() {
        return ticksPerSecond;
    }

    public int speed() {
        return speed;
    }

    /** Facteur d'avance rapide : multiplie les ticks par seconde ; le comportement simulé ne change pas. */
    public void setSpeed(int speed) {
        if (speed < 1) {
            throw new IllegalArgumentException("speed must be >= 1");
        }
        this.speed = speed;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public CustomerSpawner spawner() {
        return spawner;
    }

    public Metrics metrics() {
        return metrics;
    }

    public List<Customer> customers() {
        return List.copyOf(customers);
    }

    public List<Bus> buses() {
        return List.copyOf(buses);
    }

    public List<Uber> ubers() {
        return List.copyOf(ubers);
    }
}
