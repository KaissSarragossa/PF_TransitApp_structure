package com.transit.engine;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Les agents publient en parallèle. Seul le moteur consulte et modifie l'historique. */
public final class EventLog {

    public record Event(long tick, String text) {
    }

    private static final int HISTORY_LIMIT = 10;
    private final ConcurrentLinkedQueue<Event> pending = new ConcurrentLinkedQueue<>();
    private final ArrayDeque<Event> recent = new ArrayDeque<>();

    public void publish(Event event) {
        pending.offer(event);
    }

    /** Consomme les événements et renvoie leur nombre avant la limitation de l'historique. */
    public int drain() {
        int count = 0;
        for (Event event; (event = pending.poll()) != null; count++) {
            recent.addFirst(event);
            if (recent.size() > HISTORY_LIMIT) {
                recent.removeLast();
            }
        }
        return count;
    }

    public List<Event> recent() {
        return List.copyOf(recent);
    }
}
