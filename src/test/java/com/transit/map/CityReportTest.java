package com.transit.map;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CityReportTest {
    @TempDir Path temporaryDirectory;

    @Test
    void sqlCountsStopsAndFindsTheLongestLine() throws Exception {
        Path database = temporaryDirectory.resolve("cross.db");
        CityMap map = TestMaps.cross();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            MapStore.save(connection, map, "test-cross");
        }

        CityReport.Report report = CityReport.generate(database);
        assertEquals(2, report.lines().size());
        assertEquals(3, report.lines().stream().filter(line -> line.line() == 5).findFirst().orElseThrow().stops());
        assertEquals(4, report.lines().stream().filter(line -> line.line() == 7).findFirst().orElseThrow().stops());
        assertEquals(5, report.longestLine().line());
        assertEquals(4, report.longestLine().nodes());
    }
}
