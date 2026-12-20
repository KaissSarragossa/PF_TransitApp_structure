package com.transit.metrics;

import com.transit.engine.Snapshot;
import com.transit.model.Time;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunLogTest {

    @Test
    void twoSavesWriteTwoReadableRowsInATemporaryDatabase(@TempDir Path directory) throws Exception {
        Path database = directory.resolve("transit.db");
        long minutes = 20;
        var stats = new Snapshot.Stats(3, 1, 0, 2, 0, 6.5, 13.0, 0,
                1, 350, 1, 725, 0, 0, 0, Map.of(), new Snapshot.Occupancy(0, null));
        var snapshot = new Snapshot(minutes * Time.TICKS_PER_SIM_MINUTE, List.of(), List.of(),
                stats, List.of(), 0, 1);

        RunLog.save(database, 42L, snapshot);
        RunLog.save(database, 43L, snapshot);

        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             var query = connection.createStatement();
             var rows = query.executeQuery("SELECT * FROM run_stats ORDER BY id")) {
            for (long seed : List.of(42L, 43L)) {
                assertTrue(rows.next());
                assertEquals(seed, rows.getLong("seed"));
                assertEquals(minutes, rows.getLong("simulated_minutes"));
                assertEquals(2, rows.getLong("delivered"));
                assertEquals(6.5, rows.getDouble("average_wait"));
                assertEquals(1_075, rows.getLong("revenue_cents"));
                String savedAt = rows.getString("saved_at");
                assertDoesNotThrow(() -> LocalDateTime.parse(savedAt));
            }
            assertFalse(rows.next());
        }
    }
}
