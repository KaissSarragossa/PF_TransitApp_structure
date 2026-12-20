package com.transit.engine;

import com.transit.agent.BusStops;
import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.agent.UberRequests;
import com.transit.metrics.Metrics;
import com.transit.model.TestMaps;
import com.transit.settings.Settings;
import com.transit.trip.Fares;
import com.transit.trip.UberRide;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DispatcherTest {

    @Test
    void nearestOverallPairWinsEvenWhenItsUberIsListedSecond() {
        var map = TestMaps.street();
        var first = new Uber("U1", map, 0, new Random(1));
        var second = new Uber("U2", map, 2, new Random(2));
        var near = customer(1, 2, 0);
        var far = customer(2, 4, 0);

        new Dispatcher(map).assign(List.of(first, second), List.of(near, far));
        assertEquals(Customer.State.ASSIGNED, near.state());
        assertEquals(Customer.State.ASSIGNED, far.state());

        second.update(1);
        first.update(1);
        assertEquals(Customer.State.IN_TRANSIT, near.state());
        assertEquals(Customer.State.ASSIGNED, far.state());
    }

    @Test
    void fifoDispatcherReservesThreeCustomersInArrivalOrder() {
        var map = TestMaps.street();
        var oldest = customer(3, 4, 10);
        var middle = customer(2, 2, 20);
        var newest = customer(1, 0, 30);
        var customers = List.of(newest, oldest, middle);
        var requests = new UberRequests();
        var dispatcher = new Dispatcher(map, "fifo");
        var ubers = new ArrayList<Uber>();

        // Un seul nouvel Uber libre à chaque tour, au même nœud que le dernier arrivé.
        List<Customer> expectedOrder = List.of(oldest, middle, newest);
        for (int turn = 0; turn < expectedOrder.size(); turn++) {
            ubers.add(new Uber("U" + turn, map, 0, new Random(turn)));
            requests.refresh(customers);
            dispatcher.assign(ubers, requests.open());

            for (int i = 0; i < expectedOrder.size(); i++) {
                Customer.State expected = i <= turn ? Customer.State.ASSIGNED : Customer.State.WAITING;
                assertEquals(expected, expectedOrder.get(i).state(), "Client " + expectedOrder.get(i).id());
            }
        }
    }

    private Customer customer(int id, int pickup, long waitingSince) {
        return new Customer(id, List.of(new UberRide(pickup, 3)), waitingSince,
                new BusStops(), new Metrics(), Fares.of(Settings.defaults().fares()));
    }
}
