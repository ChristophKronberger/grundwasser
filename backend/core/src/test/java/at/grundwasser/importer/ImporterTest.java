package at.grundwasser.importer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static at.grundwasser.importer.SourcesTest.*;

class ImporterTest {
    @Test void failureKeepsPreviousResultAndRetryIsSafe(@TempDir Path home) throws Exception {
        var config = Map.of("STATION_IDS", "000001", "GROUNDWATER_HOME", home.toString());
        String[] fetch = {"fetch"};
        var original = System.err;
        var errors = new ByteArrayOutputStream();
        try {
            System.setErr(new PrintStream(errors));
            assertEquals(1, Importer.run(fetch, Map.of(), () -> fail("unexpected network call")));
            assertEquals(0, Importer.run(fetch, config, () -> ZRXP.getBytes()));
            Path output = home.resolve("series.csv");
            String before = Files.readString(output);
            assertFalse(before.contains("000002"));
            assertEquals(1, Importer.run(fetch, config, () -> { throw new IOException("private-url"); }));
            assertEquals(before, Files.readString(output));
            assertEquals(0, Importer.run(fetch, config, () -> ZRXP.getBytes()));
            assertEquals(2, Files.readAllLines(output).size());
            assertEquals(List.of("INVALID_STATION_CONFIGURATION", "IMPORT_FAILED"),
                    errors.toString().lines().toList());
        } finally {
            System.setErr(original);
        }
    }

    @Test void distinctResolutionsAndGap(@TempDir Path home) throws Exception {
        var archive = new Archive(home, SELECTED);
        archive.ingest("ehyd", NOW, CSV.getBytes());
        archive.ingest("ooe", NOW, ZRXP.replace("20260701", "20260513").replace(" -777", " 100").getBytes());
        var points = SeriesView.build(archive.rebuild().values(), LocalDate.of(2026, 6, 1));
        assertEquals(1, points.stream().filter(p -> p.resolution().equals("MONTH") && p.value() != null).count());
        assertTrue(points.stream().anyMatch(p -> p.start().equals(LocalDateTime.of(2026,5,1,0,0))
                && p.quality().equals("GAP")));
        assertEquals(1, points.stream().filter(p -> p.resolution().equals("HOUR")).count());
    }

    @Test void failedRebuildIsAtomic(@TempDir Path home) throws Exception {
        var archive = new Archive(home.resolve("raw"), SELECTED);
        archive.ingest("ooe", NOW, ZRXP.getBytes());
        var day = LocalDate.of(2026,7,2);
        Importer.publish(home, archive, day);
        Path output = home.resolve("series.csv");
        String before = Files.readString(output);
        Path bad = home.resolve("raw/1_0_ooe_bad.gz");
        Files.writeString(bad, "broken");
        assertThrows(IOException.class, () -> Importer.publish(home, archive, day.plusYears(3)));
        assertEquals(before, Files.readString(output));
        Files.delete(bad);
        Importer.publish(home, archive, day.plusYears(3));
        assertTrue(Files.readString(output).contains(";DAY;"));
    }
}
