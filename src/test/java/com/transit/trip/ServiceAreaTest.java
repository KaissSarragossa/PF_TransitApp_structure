package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServiceAreaTest {
    @Test
    void breadthFirstDistancesMatchStreetLayout() {
        int[] distances = ServiceArea.distancesFrom(TestMaps.street(), 0);
        assertEquals(0, distances[0]);
        assertEquals(1, distances[1]);
        assertEquals(2, distances[2]);
        assertEquals(3, distances[3]);
        assertEquals(3, distances[4]);
    }

    @Test
    void zeroDistanceZoneContainsOnlyTheStartingIntersection() {
        CityMap map = TestMaps.street();
        int[] distances = ServiceArea.distancesFrom(map, 0);
        long count = map.intersectionIds().stream().filter(id -> distances[id] >= 0 && distances[id] <= 0).count();
        assertEquals(1, count);
    }
}
