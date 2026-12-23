package at.grundwasser.measurements;

import at.grundwasser.well.WellException;
import at.grundwasser.well.WellJson;
import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellProfile;
import at.grundwasser.well.WellStore;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ManualMeasurementQueryTest {
    private static WellProfile.WellState state(int day, String point, WellMeasure depth) {
        return new WellProfile.WellState(LocalDate.of(2032, 8, day), "Synthetic", "Schachtbrunnen", null,
                point, "Synthetic point", depth, WellMeasure.unknown(), WellMeasure.unknown(),
                WellMeasure.unknown(), null, WellMeasure.unknown(), null);
    }

    @Test void profileCorrectionsAreReevaluatedWithoutChangingMeasurements() throws Exception {
        var rows = ManualMeasurements.parse(ManualMeasurements.HEADER + "\n15.08.2032;17:30;6\n16.08.2032;17:30;6");
        var clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        var series = ManualMeasurements.merge(null, "TEST-A", rows.rows().stream().map(row -> ManualMeasurements.revision(row, clock)).toList());
        class FakeStore implements ManualMeasurements.Store {
            public Optional<ManualMeasurements.Stored> read() { return Optional.of(new ManualMeasurements.Stored(series, "etag")); }
            public void create(ManualMeasurements.Series s) { fail("write during query"); }
            public void replace(ManualMeasurements.Series s, String e) { fail("write during query"); }
        }
        class FakeProfile implements WellStore {
            StoredWell current;
            boolean deny;
            public Optional<StoredWell> readCurrent() {
                if (deny) throw new WellException("ACCESS_DENIED");
                return Optional.ofNullable(current);
            }
            public Optional<StoredWell> readVersion(String id) { throw new UnsupportedOperationException(); }
            public List<VersionInfo> listVersions() { throw new UnsupportedOperationException(); }
            public String writeIfAbsent(WellJson.WellRevision r) { throw new UnsupportedOperationException(); }
            public String writeIfMatch(WellJson.WellRevision r, String e) { throw new UnsupportedOperationException(); }
            void set(String revision, WellProfile.WellState... states) {
                current = new StoredWell("synthetic-version", "etag", new WellJson.WellRevision(revision, Instant.EPOCH,
                        new WellProfile(1, "TEST-A", List.of(states))));
            }
        }
        var store = new FakeStore();
        var profile = new FakeProfile();
        var adapter = ManualMeasurements.profileSource(profile);
        var missing = ManualMeasurements.query(store, adapter);
        assertEquals("PROFILE_MISSING", missing.getFirst().status());
        assertNull(missing.getFirst().measuringPointId());
        assertTrue(missing.getFirst().waterColumnCm().isUnknown());
        profile.deny = true;
        assertEquals("ACCESS_DENIED", assertThrows(WellException.class, () -> ManualMeasurements.query(store, adapter)).code());
        profile.deny = false;
        var second = state(16, "MP-2", WellMeasure.measured(new BigDecimal("8")));
        profile.set("r1", second);
        assertEquals("PROFILE_STATE_MISSING", ManualMeasurements.query(store, adapter).getFirst().status());
        profile.set("r2", state(15, "MP-1", WellMeasure.estimated(new BigDecimal("7"))), second);
        var result = ManualMeasurements.query(store, adapter);
        assertEquals("MP-1", result.getFirst().measuringPointId());
        assertEquals("MP-2", result.getLast().measuringPointId());
        assertEquals("r2", result.getFirst().profileRevision());
        assertTrue(result.getFirst().waterColumnCm().isEstimated());
        assertEquals(0, new BigDecimal("100").compareTo(result.getFirst().waterColumnCm().min()));
        assertEquals(0, new BigDecimal("200").compareTo(result.getLast().waterColumnCm().min()));
        profile.set("r3", state(15, "MP-1", WellMeasure.estimated(new BigDecimal("7.10"))), second);
        var corrected = ManualMeasurements.query(store, adapter);
        assertEquals("r3", corrected.getFirst().profileRevision());
        assertEquals(0, new BigDecimal("110").compareTo(corrected.getFirst().waterColumnCm().min()));
        assertEquals(result.getFirst().measurement(), corrected.getFirst().measurement());
        var directory = java.nio.file.Files.createTempDirectory("manual-query-test");
        var history = directory.resolve("history.json");
        var query = directory.resolve("query.json");
        try {
            assertEquals(0, ManualMeasurements.run(new String[]{"history", history.toString()}, Map.of(), System.out, System.err, () -> store, clock, adapter));
            assertEquals(series, ManualMeasurements.parseJson(java.nio.file.Files.readString(history)));
            assertEquals(0, ManualMeasurements.run(new String[]{"query", query.toString()}, Map.of(), System.out, System.err, () -> store, clock, adapter));
            var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(java.nio.file.Files.readString(query));
            assertEquals("r3", json.get(0).path("profileRevision").asText());
            assertEquals("ESTIMATED", json.get(0).path("waterColumnCm").path("quality").asText());
        } finally {
            java.nio.file.Files.deleteIfExists(history);
            java.nio.file.Files.deleteIfExists(query);
            java.nio.file.Files.deleteIfExists(directory);
        }
    }
}
