package com.transit.trip;

import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/** Rouler sur le réseau routier. Chaque tronçon coûte une minute simulée. */
public final class Roads {

    private static final int UNVISITED = -1;

    private Roads() {
    }

    // FAIT Q14 : trouver la route par parcours en largeur.
    public static List<Integer> fastestRoute(CityMap map, int from, int to) {
        return bfsRoute(map, from, to);
    }

    /** Renvoie le chemin avec le moins de tronçons, départ et arrivée inclus. */
    public static List<Integer> bfsRoute(CityMap map, int from, int to) {
        int[] previous = new int[map.nodeCount()];
        Arrays.fill(previous, UNVISITED);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        previous[from] = from;
        queue.addLast(from);
        while (previous[to] == UNVISITED && !queue.isEmpty()) {
            int current = queue.removeFirst();
            for (int next : map.neighbors(current)) {
                if (previous[next] == UNVISITED) {
                    previous[next] = current;
                    if (next == to) {
                        break;
                    }
                    queue.addLast(next);
                }
            }
        }
        if (previous[to] == UNVISITED) {
            throw new NoSuchElementException("Aucune route de " + from + " à " + to);
        }

        List<Integer> path = new ArrayList<>();
        for (int node = to; node != from; node = previous[node]) {
            path.add(node);
        }
        path.add(from);
        Collections.reverse(path);
        return path;
    }
}
