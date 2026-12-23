package at.grundwasser.measurements;

import at.grundwasser.well.WellException;

import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ManualMeasurementsTest {
    @Test void parsesStrictCsvAndRejectsBadRowsAndDuplicateDays() {
        assertEquals("EMPTY_FILE", ManualMeasurements.parse("").errors().getFirst().code());
        assertTrue(ManualMeasurements.parse(ManualMeasurements.HEADER).errors().size()>0);
        var good=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6,25");
        assertTrue(good.valid()); assertEquals("6.25",good.rows().getFirst().depth().toPlainString());
        assertEquals(2,ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6,2\n15.08.2032;18:30;6,20").errors().size());
        assertFalse(ManualMeasurements.parse(ManualMeasurements.HEADER+"\n29.02.2031;17:30;0\n15.08.2032;17:30;-1\n15.08.2032;17:30;").valid());
        assertEquals("INVALID_COLUMN_COUNT",ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6;extra").errors().getFirst().code());
        assertEquals("INVALID_HEADER", ManualMeasurements.parse("invalid\n15.08.2032;17:30;6").errors().getFirst().code());
        assertTrue(ManualMeasurements.parse(ManualMeasurements.HEADER+"\n29.02.2032;17:30;0").valid());
        assertEquals("INVALID_DATE", ManualMeasurements.parse(ManualMeasurements.HEADER+"\n29.02.2031;17:30;0").errors().getFirst().code());
        assertEquals("INVALID_TIME", ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;;0").errors().getFirst().code());
        assertEquals(List.of(2, 3), ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6\n15.08.2032;18:30;7").errors().stream().map(ManualMeasurements.CsvError::line).toList());
    }
    @Test void handlesViennaOffsetAndDstTransitions() {
        var row=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;00:15;6,25").rows().getFirst();
        var observation = ManualMeasurements.revision(row, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        assertEquals(Instant.parse("2032-08-14T22:15:00Z"), observation.measuredAt());
        assertEquals(Instant.EPOCH, observation.capturedAt());
        assertEquals("LIGHT_PROBE", observation.method());
        assertEquals("m", observation.unit());
        assertEquals(LocalDate.of(2032, 8, 15), observation.date());
        var winter=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.01.2032;00:15;6").rows().getFirst();
        assertEquals(ZoneOffset.ofHours(1),ManualMeasurements.revision(winter,Clock.systemUTC()).offset());
        var spring=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n28.03.2032;02:30;6").rows().getFirst();
        assertEquals("NONEXISTENT_LOCAL_TIME",assertThrows(WellException.class,()->ManualMeasurements.revision(spring,Clock.systemUTC())).code());
        var fall=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n31.10.2032;02:30;6").rows().getFirst();
        assertEquals("AMBIGUOUS_LOCAL_TIME",assertThrows(WellException.class,()->ManualMeasurements.revision(fall,Clock.systemUTC())).code());
    }
    @Test void mergesRevisionsAndKeepsFormattingEquivalentValuesUnchanged() {
        var clock=Clock.fixed(Instant.parse("2032-08-15T00:00:00Z"),ZoneOffset.UTC);
        var a=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6,2").rows().getFirst();
        var b=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;18:30;6,20").rows().getFirst();
        var s=ManualMeasurements.merge(null,"TEST-A",List.of(ManualMeasurements.revision(a,clock)));
        var same=ManualMeasurements.merge(s,"TEST-A",List.of(ManualMeasurements.revision(ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;17:30;6,20").rows().getFirst(),clock)));
        assertEquals(1,same.days().getFirst().revisions().size());
        var corrected=ManualMeasurements.merge(same,"TEST-A",List.of(ManualMeasurements.revision(b,clock)));
        assertEquals(2,corrected.days().getFirst().revisions().size());
        assertTrue(ManualMeasurements.json(corrected).contains("\"depthText\":\"6,2\""));
        var third=ManualMeasurements.parse(ManualMeasurements.HEADER+"\n15.08.2032;18:30;6,123456789012345678900").rows().getFirst();
        var latest=ManualMeasurements.merge(corrected,"TEST-A",List.of(ManualMeasurements.revision(third,clock)));
        var restored=ManualMeasurements.parseJson(ManualMeasurements.json(latest));
        assertEquals(latest,restored);
        assertEquals(List.of("6,2", "6,20", "6,123456789012345678900"), restored.days().getFirst().revisions().stream().map(ManualMeasurements.Revision::depthText).toList());
        assertEquals(third.depth().stripTrailingZeros(),restored.days().getFirst().current().depthMetres());
        assertEquals(clock.instant(),restored.days().getFirst().current().capturedAt());
        assertThrows(WellException.class,()->ManualMeasurements.merge(corrected,"OTHER",List.of()));
    }
    @Test void rejectsInvalidCsvBeforeCallingStore() throws Exception {
        class Fake implements ManualMeasurements.Store { int reads,writes; ManualMeasurements.Stored stored;
            public Optional<ManualMeasurements.Stored> read(){reads++;return Optional.ofNullable(stored);}
            public void create(ManualMeasurements.Series s){writes++;stored=new ManualMeasurements.Stored(s,"e1");}
            public void replace(ManualMeasurements.Series s,String e){writes++;stored=new ManualMeasurements.Stored(s,"e2");}}
        Fake store=new Fake(); var file=java.nio.file.Files.createTempFile("manual-test", ".csv");
        try { java.nio.file.Files.writeString(file,ManualMeasurements.HEADER+"\n15.08.2032;17:30;6\n16.08.2032;bogus;7");
            assertThrows(WellException.class,()->ManualMeasurements.importRows(store,"TEST-A",file,Clock.systemUTC()));
            assertEquals(0,store.reads); assertEquals(0,store.writes);
            java.nio.file.Files.writeString(file,ManualMeasurements.HEADER+"\n15.08.2032;17:30;6,2");
            ManualMeasurements.importRows(store,"TEST-A",file,Clock.systemUTC());
            assertEquals(1,store.writes); ManualMeasurements.importRows(store,"TEST-A",file,Clock.systemUTC()); assertEquals(1,store.writes);
        } finally {java.nio.file.Files.deleteIfExists(file);}
    }
    @Test void cliReportsChangesAndDoesNotOverwriteConflictsOrExposeInput() throws Exception {
        class Fake implements ManualMeasurements.Store {
            ManualMeasurements.Stored stored;
            int writes;
            boolean conflict, denyRead;
            public Optional<ManualMeasurements.Stored> read() {
                if (denyRead) throw new WellException("ACCESS_DENIED");
                return Optional.ofNullable(stored);
            }
            public void create(ManualMeasurements.Series series) {
                writes++;
                stored = new ManualMeasurements.Stored(series, "e1");
            }
            public void replace(ManualMeasurements.Series series, String eTag) {
                assertEquals(stored.eTag(), eTag);
                writes++;
                if (conflict) throw new WellException("CONFLICT");
                stored = new ManualMeasurements.Stored(series, "e2");
            }
        }
        Fake store = new Fake();
        var file = java.nio.file.Files.createTempFile("PRIVATE-PATH-MARKER", ".csv");
        var output = new java.io.ByteArrayOutputStream();
        var stream = new java.io.PrintStream(output);
        var config = Map.of("MANUAL_WELL_ID", "PRIVATE-ID-MARKER");
        String[] args = {"import", file.toString()};
        var clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        try {
            java.nio.file.Files.writeString(file, ManualMeasurements.HEADER+"\n15.08.2032;17:30;123,456\n16.08.2032;17:30;7");
            store.denyRead = true;
            assertEquals(1, ManualMeasurements.run(args, config, stream, stream, () -> store, clock));
            assertEquals(0, store.writes);
            assertTrue(output.toString().contains("ACCESS_DENIED"));
            store.denyRead = false;
            assertEquals(0, ManualMeasurements.run(args, config, stream, stream, () -> store, clock));
            assertEquals(1, store.writes);
            assertTrue(output.toString().contains("new days=2 corrected days=0"));
            java.nio.file.Files.writeString(file, ManualMeasurements.HEADER+"\n16.08.2032;17:30;7,0");
            assertEquals(0, ManualMeasurements.run(args, config, stream, stream, () -> store, clock));
            assertEquals(1, store.writes);
            assertEquals(2, store.stored.series().days().size());
            assertEquals(1, ManualMeasurements.run(args, Map.of("MANUAL_WELL_ID", "OTHER"), stream, stream, () -> store, clock));
            assertEquals(1, store.writes);
            java.nio.file.Files.writeString(file, ManualMeasurements.HEADER+"\n16.08.2032;18:30;7\n17.08.2032;17:30;7");
            var before = store.stored;
            store.conflict = true;
            assertEquals(1, ManualMeasurements.run(args, config, stream, stream, () -> store, clock));
            assertEquals(2, store.writes);
            assertEquals(before, store.stored);
            assertTrue(output.toString().contains("new days=1 corrected days=1"));
            assertTrue(output.toString().contains("CONFLICT"));
            store.conflict = false;
            assertEquals(0, ManualMeasurements.run(args, config, stream, stream, () -> store, clock));
            assertEquals(3, store.writes);
            assertEquals(3, store.stored.series().days().size());
            assertFalse(output.toString().contains("PRIVATE-PATH-MARKER"));
            assertFalse(output.toString().contains("PRIVATE-ID-MARKER"));
            assertFalse(output.toString().contains("123,456"));
        } finally { java.nio.file.Files.deleteIfExists(file); }
    }
    @Test void measuresSyntheticThreeYearDocumentSize() {
        var start = LocalDate.of(2030, 1, 1);
        var revisions = new ArrayList<ManualMeasurements.Revision>();
        var formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.uuuu");
        var clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        for (int day = 0; day < 1095; day++) {
            String date = start.plusDays(day).format(formatter);
            for (String depth : List.of("6,20", "6,25")) {
                var input = ManualMeasurements.parse(ManualMeasurements.HEADER + "\n" + date + ";17:30;" + depth).rows().getFirst();
                revisions.add(ManualMeasurements.revision(input, clock));
            }
        }
        var series = ManualMeasurements.merge(null, "TEST-A", revisions);
        var json = ManualMeasurements.json(series);
        assertEquals(1095, series.days().size());
        assertEquals(series, ManualMeasurements.parseJson(json));
        System.out.println("synthetic document bytes=" + json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
    }
}
