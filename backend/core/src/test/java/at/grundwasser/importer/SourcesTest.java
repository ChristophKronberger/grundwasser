package at.grundwasser.importer;

import java.time.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SourcesTest {
    static final Instant NOW = Instant.parse("2026-07-01T12:00:00Z");
    static final Stations SELECTED = new Stations("000001");
    static final String ZRXP = """
            #SANR000001|*|CNAMEGWS|*|
            #TZUTC+1|*|RINVAL-777|*|
            #CUNITm|*|
            #LAYOUT(timestamp,value,status)|*|
            20260701120000 -777 140
            #SANR000002|*|CNAMEGWS|*|
            20260701120000 999 140
            """;
    static final String CSV = """
            HZB-Nummer: ;000001
            Exportzeitreihe: ;GWS,I,Mit,M,1,A,Z,0,,,
            Einheit: ;m ü.A.
            Werte:
            01.04.2026 00:00:00 ;100,20;
            01.05.2026 00:00:00 ;Lücke;
            """;

    @Test void selectedSummerMissing() {
        var rows = Sources.parse("ooe", ZRXP.getBytes(), SELECTED, NOW);
        assertEquals(1, rows.size());
        var row = rows.getFirst();
        assertNull(row.value());
        assertEquals("140", row.status());
        assertEquals(NOW.minusSeconds(3600), row.key().utc());
    }

    @Test void offlineRepeatAndMismatch(@TempDir Path path) throws Exception {
        var archive = new Archive(path, SELECTED);
        archive.ingest("ehyd", NOW, CSV.getBytes());
        archive.ingest("ehyd", NOW.plusSeconds(1), CSV.getBytes());
        var before = archive.rebuild();
        assertEquals(2, before.size());
        assertEquals(1, before.values().stream().filter(r -> r.value() == null).count());
        for (String invalid : List.of(CSV.replace("000001", "000002"), "HZB-Nummer: ;000002\n" + CSV)) {
            assertEquals("STATION_MISMATCH", assertThrows(IllegalArgumentException.class,
                    () -> archive.ingest("ehyd", NOW, invalid.getBytes())).getMessage());
        }
        assertEquals(before, archive.rebuild());
    }

    @Test void recoveryAndCorrections(@TempDir Path path) throws Exception {
        var archive = new Archive(path, SELECTED);
        byte[] raw = ZRXP.replace(" -777", " 100.10").getBytes();
        archive.ingest("ooe", NOW, raw);
        try (var files = Files.list(path)) {
            assertArrayEquals(raw, Archive.read(files.findFirst().orElseThrow()));
        }
        assertThrows(IllegalArgumentException.class, () -> archive.ingest("ooe", NOW, new byte[0]));
        assertEquals(NOW, archive.rebuild().values().iterator().next().retrieved());
        archive.ingest("ooe", NOW.plusSeconds(2), ZRXP.replace(" -777", " 100.20").getBytes());
        archive.ingest("ooe", NOW.plusSeconds(1), raw);
        var rows = new Archive(path, SELECTED).rebuild();
        assertEquals(1, rows.size());
        assertEquals("100.20", rows.values().iterator().next().value().toPlainString());
    }
}
