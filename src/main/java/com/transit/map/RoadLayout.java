package com.transit.map;

import com.transit.model.Edge;
import com.transit.settings.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Les intersections et les routes qui les relient, avant le découpage en tronçons.
 *
 * @param intersections positions des intersections ; l'indice d'une intersection est son identifiant
 * @param roads         routes non orientées entre indices d'intersections
 */
record RoadLayout(List<Point> intersections, List<Edge> roads) {

    /** Aucune intersection plus près que ça du bord de la carte. */
    static final double MARGIN = 150;
    /** Points tirés au hasard par l'échantillonneur ; assez pour remplir même la ville la plus dense permise. */
    static final int SAMPLING_ATTEMPTS = 30_000;

    /** Décalage maximal d'une intersection du damier, en pixels. */
    private static final double GRID_JITTER = 5;

    record Point(double x, double y) {
        double distanceTo(Point o) {
            return Math.hypot(x - o.x, y - o.y);
        }
    }

    // FAIT Q15 : sélectionner le mode de génération des rues.
    static RoadLayout generate(Settings.City city, Random rng) {
        if (city.roadLayout() == Settings.RoadLayout.GRID) {
            return grid(city, rng);
        }
        List<Point> intersections = sampleIntersections(city, rng);
        return new RoadLayout(intersections, gabrielGraph(intersections));
    }

    /** Génère une grille centrée et réserve la place du décalage dans la marge utile. */
    private static RoadLayout grid(Settings.City city, Random rng) {
        double spacing = city.intersectionSpacing();
        int columns = 1 + (int) ((city.width() - 2 * (MARGIN + GRID_JITTER)) / spacing);
        int rows = 1 + (int) ((city.height() - 2 * (MARGIN + GRID_JITTER)) / spacing);
        double left = (city.width() - (columns - 1) * spacing) / 2;
        double top = (city.height() - (rows - 1) * spacing) / 2;
        int[][] ids = new int[rows][columns];
        List<Point> intersections = new ArrayList<>(rows * columns);
        List<Edge> roads = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                ids[row][col] = intersections.size();
                intersections.add(new Point(left + col * spacing + rng.nextDouble(-GRID_JITTER, GRID_JITTER),
                        top + row * spacing + rng.nextDouble(-GRID_JITTER, GRID_JITTER)));
            }
        }
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int id = ids[row][col];
                if (col + 1 < columns) {
                    roads.add(new Edge(id, ids[row][col + 1]));
                }
                if (row + 1 < rows) {
                    roads.add(new Edge(id, ids[row + 1][col]));
                }
            }
        }
        return new RoadLayout(intersections, roads);
    }

    /**
     * Échantillonnage de Poisson par « lancer de fléchettes » : on garde un point au hasard seulement s'il est loin de tous les autres.
     */
    static List<Point> sampleIntersections(Settings.City city, Random rng) {
        List<Point> points = new ArrayList<>();
        double minX = MARGIN, maxX = city.width() - MARGIN;
        double minY = MARGIN, maxY = city.height() - MARGIN;
        for (int attempt = 0; attempt < SAMPLING_ATTEMPTS; attempt++) {
            Point candidate = new Point(minX + rng.nextDouble() * (maxX - minX), minY + rng.nextDouble() * (maxY - minY));
            if (points.stream().allMatch(p -> p.distanceTo(candidate) >= city.intersectionSpacing())) {
                points.add(candidate);
            }
        }
        return points;
    }

    /**
     * La route (i, j) existe si et seulement si aucun autre point n'est dans le cercle de diamètre [i, j].
     * Le résultat est planaire et contient l'arbre couvrant minimal, donc il est connexe.
     */
    static List<Edge> gabrielGraph(List<Point> points) {
        List<Edge> roads = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            for (int j = i + 1; j < points.size(); j++) {
                if (circleIsEmpty(points, i, j)) {
                    roads.add(new Edge(i, j));
                }
            }
        }
        return roads;
    }

    /** Test de Gabriel : aucun autre point dans le cercle de diamètre [i, j]. */
    private static boolean circleIsEmpty(List<Point> points, int i, int j) {
        Point p = points.get(i), q = points.get(j);
        Point center = new Point((p.x() + q.x()) / 2, (p.y() + q.y()) / 2);
        double radius = p.distanceTo(q) / 2;
        for (int k = 0; k < points.size(); k++) {
            if (k != i && k != j && points.get(k).distanceTo(center) < radius) {
                return false;
            }
        }
        return true;
    }
}
