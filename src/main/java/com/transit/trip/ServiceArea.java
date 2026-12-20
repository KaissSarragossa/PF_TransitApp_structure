package com.transit.trip;

import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Calcul de la zone accessible autour de l'arrêt desservi par le plus de lignes. */
public final class ServiceArea {
    public static final int MAX_DISTANCE = 10;
    private ServiceArea() { }

    public record Zone(int stopId, int intersectionCount, int maxDistance) { }

    /** BFS : -1 désigne un nœud inaccessible depuis le départ. */
    public static int[] distancesFrom(CityMap map, int start) {
        int[] distances = new int[map.nodeCount()];
        Arrays.fill(distances, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        distances[start] = 0;
        queue.addLast(start);
        while (!queue.isEmpty()) {
            int current = queue.removeFirst();
            for (int neighbor : map.neighbors(current)) {
                if (distances[neighbor] == -1) {
                    distances[neighbor] = distances[current] + 1;
                    queue.addLast(neighbor);
                }
            }
        }
        return distances;
    }

    /** Choisit une fois l'arrêt le plus desservi puis compte les intersections à K tronçons ou moins. */
    public static Zone calculate(CityMap map) {
        int bestStop = -1;
        int mostLines = 0;
        for (int id : map.intersectionIds()) {
            int lineCount = map.linesAt(id).size();
            if (lineCount > mostLines) {
                mostLines = lineCount;
                bestStop = id;
            }
        }
        if (bestStop < 0) throw new IllegalStateException("Aucun arrêt desservi dans la ville.");
        int[] distances = distancesFrom(map, bestStop);
        int intersections = 0;
        for (int id : map.intersectionIds()) {
            if (distances[id] >= 0 && distances[id] <= MAX_DISTANCE) intersections++;
        }
        return new Zone(bestStop, intersections, MAX_DISTANCE);
    }
}
