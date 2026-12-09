package com.transit.metrics;

import com.transit.engine.Snapshot;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Enregistre un résumé de séance à la demande. */
public final class RunLog {
    private RunLog() {
    }

    public static void save(Path dbFile, long seed, Snapshot snapshot) throws SQLException {
        Snapshot.Stats stats = snapshot.stats();
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile)) {
            try (var schema = connection.createStatement()) {
                schema.execute("""
                        CREATE TABLE IF NOT EXISTS run_stats (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            saved_at TEXT NOT NULL,
                            seed INTEGER NOT NULL,
                            simulated_minutes INTEGER NOT NULL,
                            delivered INTEGER NOT NULL,
                            average_wait REAL NOT NULL,
                            revenue_cents INTEGER NOT NULL
                        )
                        """);
            }
            try (var insert = connection.prepareStatement("""
                    INSERT INTO run_stats (saved_at, seed, simulated_minutes, delivered, average_wait, revenue_cents)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """)) {
                insert.setString(1, LocalDateTime.now().toString());
                insert.setLong(2, seed);
                insert.setLong(3, snapshot.simulatedMinutes());
                insert.setLong(4, stats.delivered());
                insert.setDouble(5, stats.averageWaitMinutes());
                insert.setLong(6, stats.busRevenueCents() + stats.uberRevenueCents());
                insert.executeUpdate();
            }
        }
    }
}
