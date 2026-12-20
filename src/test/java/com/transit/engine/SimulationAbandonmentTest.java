package com.transit.engine;

import com.transit.agent.Customer;
import com.transit.model.BusLine;
import com.transit.model.CityMap;
import com.transit.model.Edge;
import com.transit.model.Node;
import com.transit.model.TestMaps;
import com.transit.model.Time;
import com.transit.settings.Settings;
import com.transit.trip.UberRide;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationAbandonmentTest {

    private static final int FIRST_SPAWN_TICK = 200;
    private static final int PATIENCE_MINUTES = 10;
    private static final long DEADLINE = FIRST_SPAWN_TICK + PATIENCE_MINUTES * Time.TICKS_PER_SIM_MINUTE;

    @Test
    void waitingCustomerLeavesExactlyWhenPatienceRunsOut() {
        try (var simulation = new Simulation(TestMaps.street(), settings(1.0))) {
            advanceTo(simulation, FIRST_SPAWN_TICK);
            assertEquals(1, simulation.customers().size());
            Customer customer = simulation.customers().getFirst();
            assertInstanceOf(UberRide.class, customer.currentRide());

            advanceTo(simulation, DEADLINE - 1);
            assertEquals(Customer.State.WAITING, customer.state());
            assertEquals(0, simulation.snapshot().stats().abandoned());

            simulation.tick();
            assertEquals(DEADLINE, simulation.snapshot().tick());
            assertEquals(Customer.State.GAVE_UP, customer.state());
            assertEquals(1, simulation.snapshot().stats().abandoned());
            assertTrue(simulation.customers().isEmpty());
        }
    }

    @Test
    void customerWhoBoardedRemainsOnTheBusWhenPatienceRunsOut() {
        try (var simulation = new Simulation(longBusLine(), settings(0.0))) {
            advanceTo(simulation, FIRST_SPAWN_TICK);
            assertEquals(1, simulation.customers().size());
            Customer customer = simulation.customers().getFirst();
            assertEquals(Customer.State.WAITING, customer.state());

            advanceTo(simulation, DEADLINE - 1);
            assertEquals(Customer.State.IN_TRANSIT, customer.state());
            assertEquals(1, simulation.metrics().boarded());

            simulation.tick();
            assertEquals(DEADLINE, simulation.snapshot().tick());
            assertEquals(Customer.State.IN_TRANSIT, customer.state());
            assertEquals(0, simulation.snapshot().stats().abandoned());
            assertEquals(List.of(customer), simulation.customers());
        }
    }

    private static Settings settings(double offNetworkShare) {
        Settings defaults = Settings.defaults();
        var fleet = new Settings.Fleet(1, 1, 0, "nearest");
        var customers = new Settings.Customers(Time.TICKS_PER_SIM_MINUTE, FIRST_SPAWN_TICK,
                1, 1.0, offNetworkShare, defaults.customers().transferMinutes(), PATIENCE_MINUTES);
        return new Settings(defaults.seed(), defaults.city(), fleet, customers, defaults.fares(),
                defaults.ticksPerSecond(), defaults.workerThreads());
    }

    /** L'unique arrêt intermédiaire permet une montée avant l'échéance, avec plusieurs tronçons à parcourir ensuite. */
    private static CityMap longBusLine() {
        int boardingStop = 23;
        int terminus = 35;
        List<Integer> route = IntStream.rangeClosed(0, terminus).boxed().toList();
        List<Node> nodes = route.stream().map(id -> new Node(id, 10 * id, 0,
                id == 0 || id == boardingStop || id == terminus
                        ? Node.Type.INTERSECTION : Node.Type.ROAD_POINT)).toList();
        List<Edge> edges = IntStream.range(0, terminus).mapToObj(id -> new Edge(id, id + 1)).toList();
        return new CityMap(400, 200, nodes, edges, List.of(new BusLine(5, route)));
    }

    private static void advanceTo(Simulation simulation, long tick) {
        while (simulation.snapshot().tick() < tick) {
            simulation.tick();
        }
    }
}
