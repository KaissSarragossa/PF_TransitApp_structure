package com.transit.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphProfileTest {
    @Test
    void countsIntersectionsAndSkipsRoadPoints() {
        var profile = TestMaps.street().graphProfile();

        assertEquals(1.5, profile.averageDegree());
        assertEquals(2, profile.mostConnected());
        assertEquals(3, profile.maxDegree());
        assertEquals(3, profile.deadEnds());
    }

    @Test
    void emptyMapHasNoMostConnectedIntersection() {
        var profile = new CityMap(200, 200, List.of(), List.of(), List.of()).graphProfile();

        assertEquals(new CityMap.GraphProfile(0, -1, 0, 0), profile);
    }
}
