package com.transit.engine;

import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.model.CityMap;
import com.transit.model.Node;

import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Apparie les Uber libres et les demandes en attente sur le thread du moteur. */
final class Dispatcher {

    private record Pairing(Uber uber, Customer customer, double distance) {
    }

    private final CityMap map;

    Dispatcher(CityMap map) {
        this.map = map;
    }

    void assign(List<Uber> ubers, List<Customer> requests) {
        if (requests.isEmpty()) {
            return;
        }
        PriorityQueue<Pairing> pairs = new PriorityQueue<>(Comparator.comparingDouble(Pairing::distance)
                .thenComparing(pair -> pair.uber().id())
                .thenComparingInt(pair -> pair.customer().id()));
        for (Uber uber : ubers) {
            if (uber.isFree()) {
                Node start = map.node(uber.dispatchNode());
                for (Customer customer : requests) {
                    Node pickup = map.node(customer.currentRide().from());
                    pairs.add(new Pairing(uber, customer, start.distanceTo(pickup)));
                }
            }
        }
        while (!pairs.isEmpty()) {
            Pairing pair = pairs.remove();
            pair.uber().assign(pair.customer());
        }
    }
}
