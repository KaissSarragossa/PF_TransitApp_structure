package com.transit.engine;

import com.transit.model.*;
import com.transit.settings.Settings;
import com.transit.trip.TripPlanner;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerSpawnerEmptyStopsTest {
    @Test
    void noOrdinaryStopMeansNoBusTripInsteadOfACrash() {
        CityMap map = new CityMap(200, 200,
                List.of(new Node(0, 0, 0, Node.Type.INTERSECTION),
                        new Node(1, 40, 0, Node.Type.INTERSECTION)),
                List.of(new Edge(0, 1)), List.of(new BusLine(5, List.of(0, 1))));
        var settings = new Settings.Customers(100, 1, 1, 1, 0, 5, 60);
        var spawner = new CustomerSpawner(map, new TripPlanner(map, 5), new Random(42), settings);
        assertTrue(spawner.nextTrips().isEmpty());
    }
}
