package com.transit.map;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Statistiques des lignes calculées directement par SQLite au démarrage. */
public final class CityReport {
    private CityReport() { }

    public record LineStats(int line, int stops) { }
    public record LongestLine(int line, int nodes) { }
    public record Report(List<LineStats> lines, LongestLine longestLine) {
        public Report { lines = List.copyOf(lines); }
    }

    public static Report generate(Path dbFile) {
        String stopsSql = """
                SELECT bln.line, COUNT(*) AS stops
                FROM bus_line_nodes bln JOIN nodes n ON n.id = bln.node
                WHERE n.type = 'INTERSECTION'
                GROUP BY bln.line
                ORDER BY stops DESC
                """;
        String longestSql = """
                SELECT line, COUNT(*) AS nodes
                FROM bus_line_nodes
                GROUP BY line
                ORDER BY nodes DESC, line ASC
                LIMIT 1
                """;
        List<LineStats> lines = new ArrayList<>();
        LongestLine longest;
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile)) {
            try (PreparedStatement statement = connection.prepareStatement(stopsSql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    lines.add(new LineStats(result.getInt("line"), result.getInt("stops")));
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(longestSql);
                 ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Aucune ligne de bus dans la base.");
                longest = new LongestLine(result.getInt("line"), result.getInt("nodes"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire les statistiques de la ville.", e);
        }
        return new Report(lines, longest);
    }
}
