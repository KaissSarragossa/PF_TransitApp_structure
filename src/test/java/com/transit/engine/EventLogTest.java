package com.transit.engine;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventLogTest {

    @Test
    void keepsTenEventsWithoutLosingAnyDuringPublication() throws Exception {
        EventLog log = new EventLog();
        List<Callable<Void>> producers = new ArrayList<>();
        for (int worker = 0; worker < 8; worker++) {
            int first = worker * 10_000;
            producers.add(() -> {
                for (int i = 0; i < 10_000; i++) {
                    log.publish(new EventLog.Event(first + i, "Test"));
                }
                return null;
            });
        }
        try (var pool = Executors.newFixedThreadPool(8)) {
            for (var result : pool.invokeAll(producers)) {
                result.get();
            }
        }
        assertEquals(80_000, log.drain());
        var history = log.recent();
        assertEquals(10, history.size());
        assertEquals(0, log.drain());

        var newest = new EventLog.Event(80_000, "Dernier");
        log.publish(newest);
        assertEquals(1, log.drain());
        assertEquals(newest, log.recent().getFirst());
        assertEquals(history.subList(0, 9), log.recent().subList(1, 10));
        assertThrows(UnsupportedOperationException.class, () -> history.add(newest));
    }
}
