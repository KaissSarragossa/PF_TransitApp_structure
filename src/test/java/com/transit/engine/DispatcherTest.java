package com.transit.engine;

import com.transit.agent.BusStops;
import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.metrics.Metrics;
import com.transit.model.TestMaps;
import com.transit.settings.Settings;
import com.transit.trip.Fares;
import com.transit.trip.UberRide;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DispatcherTest {

    @Test
    void nearestOverallPairWinsEvenWhenItsUberIsListedSecond() {
        var map = TestMaps.street();
        var first = new Uber("U1", map, 0, new Random(1));
        var second = new Uber("U2", map, 2, new Random(2));
        var near = customer(1, 2);
        var far = customer(2, 4);

        new Dispatcher(map).assign(List.of(first, second), List.of(near, far));
        assertEquals(Customer.State.ASSIGNED, near.state());
        assertEquals(Customer.State.ASSIGNED, far.state());

        second.update(1);
        first.update(1);
        assertEquals(Customer.State.IN_TRANSIT, near.state());
        assertEquals(Customer.State.ASSIGNED, far.state());
    }

    private Customer customer(int id, int pickup) {
        return new Customer(id, List.of(new UberRide(pickup, 0)), 0,
                new BusStops(), new Metrics(), Fares.of(Settings.defaults().fares()));
    }
}
