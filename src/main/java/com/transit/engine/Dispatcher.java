package com.transit.engine;

import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.model.CityMap;
import com.transit.model.Node;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Apparie les Uber libres et les demandes en attente sur le thread du moteur. */
final class Dispatcher {

    private record Pairing(Uber uber, Customer customer, double distance) {
    }

    private final CityMap map;
    private final boolean firstComeFirstServed;

    Dispatcher(CityMap map) {
        this(map, "nearest");
    }

    /** @param strategy {@code "nearest"} (paire la plus proche) ou {@code "fifo"} (le client qui attend depuis le plus longtemps d'abord) */
    Dispatcher(CityMap map, String strategy) {
        this.map = map;
        this.firstComeFirstServed = "fifo".equals(strategy);
    }

    /**
     * Stratégie FIFO (Q6) : les demandes sont servies dans l'ordre d'arrivée ({@code requests} est trié par
     * {@code waitingSince()}) ; chaque client reçoit l'Uber libre le plus proche de lui.
     */
    private void assignInArrivalOrder(List<Uber> ubers, List<Customer> requests) {
        ArrayDeque<Customer> queue = new ArrayDeque<>(requests);
        List<Uber> free = new ArrayList<>(ubers.stream().filter(Uber::isFree).toList());
        while (!queue.isEmpty() && !free.isEmpty()) {
            Customer oldest = queue.pollFirst();
            Node pickup = map.node(oldest.currentRide().from());
            Uber closest = free.stream()
                    .min(Comparator.comparingDouble((Uber u) -> map.node(u.dispatchNode()).distanceTo(pickup))
                            .thenComparing(Uber::id))
                    .orElseThrow();
            if (closest.assign(oldest)) {
                free.remove(closest);
            }
        }
    }

    void assign(List<Uber> ubers, List<Customer> requests) {
        if (requests.isEmpty()) {
            return;
        }
        if (firstComeFirstServed) {
            assignInArrivalOrder(ubers, requests);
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
