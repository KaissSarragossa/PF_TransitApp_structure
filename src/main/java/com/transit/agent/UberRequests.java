package com.transit.agent;

import com.transit.trip.UberRide;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Les clients qui attendent un Uber pendant ce tick et que personne n'a encore réservés.
 *
 * <p>Reconstruit par le thread du moteur avant la phase parallèle des Uber, puis seulement lu. Plusieurs
 * Uber peuvent voir le même client : {@link Customer#tryClaim()} décide qui l'obtient.
 */
public final class UberRequests {

    private List<Customer> open = List.of();
    private final ArrayDeque<Customer> fifo = new ArrayDeque<>();
    private List<Customer> fifoOrder = List.of();

    // TODO Q6 (FAIT) : file FIFO reconstruite à chaque tick selon waitingSince().
    public void refresh(List<Customer> customers) {
        List<Customer> requests = new ArrayList<>();
        for (Customer c : customers) {
            if (c.state() == Customer.State.WAITING && c.currentRide() instanceof UberRide) {
                requests.add(c);
            }
        }
        requests.sort(Comparator.comparingLong(Customer::waitingSince));
        open = List.copyOf(requests);
        fifo.clear();
        requests.forEach(fifo::addLast);
        fifoOrder = List.copyOf(fifo);
    }

    public List<Customer> open() {
        return open;
    }

    /** Copie stable de la file, lue en parallèle par les Uber pendant le tick. */
    public List<Customer> fifo() {
        return fifoOrder;
    }
}
