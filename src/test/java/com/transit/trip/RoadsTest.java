package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadsTest {

    @Test
    void findsExpectedRouteAndHandlesSameNode() {
        CityMap map = TestMaps.street();
        assertEquals(List.of(4, 2, 1, 0), Roads.fastestRoute(map, 4, 0));
        assertEquals(List.of(2), Roads.fastestRoute(map, 2, 2));
    }

    @Test
    void agreesWithDijkstraOnOneHundredRoutes() {
        CityMap map = TestMaps.defaultCity();
        Random random = new Random(14);
        for (int i = 0; i < 100; i++) {
            int from = random.nextInt(map.nodeCount());
            int to = random.nextInt(map.nodeCount());
            List<Integer> path = Roads.fastestRoute(map, from, to);
            var reference = ShortestPath.find(List.of(from), n -> n == to,
                    n -> Arrays.stream(map.neighbors(n))
                            .mapToObj(next -> new ShortestPath.Step<>(next, 1)).toList()).orElseThrow();
            assertEquals(reference.nodes().size(), path.size());
            assertEquals(from, path.getFirst());
            assertEquals(to, path.getLast());
            for (int j = 1; j < path.size(); j++) {
                assertTrue(map.areAdjacent(path.get(j - 1), path.get(j)));
            }
        }
    }
}
