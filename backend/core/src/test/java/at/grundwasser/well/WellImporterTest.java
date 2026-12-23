package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class WellImporterTest {

    static final class InMemoryWellStore implements WellStore {
        final Map<String, StoredWell> versions = new LinkedHashMap<>();
        final List<VersionInfo> history = new ArrayList<>();
        String latestVersionId;
        int writeCount = 0;

        @Override
        public Optional<StoredWell> readCurrent() {
            return latestVersionId == null ? Optional.empty() : Optional.of(versions.get(latestVersionId));
        }

        @Override
        public Optional<StoredWell> readVersion(String versionId) {
            return Optional.ofNullable(versions.get(versionId));
        }

        @Override
        public List<VersionInfo> listVersions() {
            return List.copyOf(history);
        }

        @Override
        public String writeIfAbsent(WellJson.WellRevision revision) {
            if (latestVersionId != null) throw new WellException("CONFLICT");
            return save(revision);
        }

        @Override
        public String writeIfMatch(WellJson.WellRevision revision, String expectedETag) {
            if (latestVersionId == null) throw new WellException("CONFLICT");
            StoredWell current = versions.get(latestVersionId);
            if (!current.eTag().equals(expectedETag)) throw new WellException("CONFLICT");
            return save(revision);
        }

        private String save(WellJson.WellRevision revision) {
            writeCount++;
            String vId = "v" + writeCount;
            String eTag = "etag-" + writeCount;
            versions.put(vId, new StoredWell(vId, eTag, revision));
            history.replaceAll(info -> new VersionInfo(info.versionId(), info.lastModified(), info.eTag(), false));
            history.add(new VersionInfo(vId, revision.recordedAt(), eTag, true));
            latestVersionId = vId;
            return vId;
        }
    }

    @Test
    void explicitSnapshotRejectsConcurrentCreationAndStaleUpdate() throws Exception {
        var store = new InMemoryWellStore();
        var original = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        var clock = Clock.fixed(Instant.parse("2026-12-22T06:00:00Z"), ZoneOffset.UTC);
        var absent = store.readCurrent();
        WellImporter.importProfile(store, original, clock);
        assertThrows(WellException.class, () ->
                WellImporter.importProfile(store, original, clock, absent, preview -> {}));
        var stale = store.readCurrent();
        var phase = original.states().get(0);
        var corrected = new WellProfile.WellState(phase.validFrom(), "Korrektur", phase.constructionType(),
                phase.material(), phase.measuringPointId(), phase.measuringPointDescription(),
                WellMeasure.measured(new BigDecimal("7.25")), phase.pumpTop(), phase.suctionTop(),
                phase.innerDiameter(), phase.elevation(), phase.heightAboveGround(), phase.location());
        var updated = new WellProfile(original.schemaVersion(), original.wellId(),
                List.of(corrected, original.states().get(1)));
        WellImporter.importProfile(store, updated, clock);
        assertThrows(WellException.class, () ->
                WellImporter.importProfile(store, updated, clock, stale, preview -> {}));
        assertEquals(2, store.writeCount);
    }

    @Test
    void rejectsDuplicateStartDateWithoutWrite() throws Exception {
        var store = new InMemoryWellStore();
        var profile = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        var clock = Clock.systemUTC();
        WellImporter.importProfile(store, profile, clock);
        var duplicate = new WellProfile(1, profile.wellId(),
                List.of(profile.states().getFirst(), profile.states().getFirst()));
        assertEquals("DUPLICATE_DATE", assertThrows(WellException.class,
                () -> WellImporter.importProfile(store, duplicate, clock)).code());
        assertEquals(1, store.writeCount);
    }

    @Test
    void skipsWriteWhenReorderedStatesAndDifferentClockMatchSemantically() throws Exception {
        var store = new InMemoryWellStore();
        WellProfile full = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));

        Clock t1 = Clock.fixed(Instant.parse("2026-12-22T06:00:00Z"), ZoneOffset.UTC);
        var r1 = WellImporter.importProfile(store, full, t1);
        assertEquals(WellImporter.ChangeKind.CREATED, r1.kind());
        assertEquals(1, store.writeCount);

        var reversed = new WellProfile(full.schemaVersion(), full.wellId(),
                List.of(full.states().get(1), full.states().get(0)));
        Clock t2 = Clock.fixed(Instant.parse("2026-12-22T07:30:00Z"), ZoneOffset.UTC);
        var r2 = WellImporter.importProfile(store, reversed, t2);
        assertEquals(WellImporter.ChangeKind.UNCHANGED, r2.kind());
        assertEquals("v1", r2.versionId());
        assertEquals(1, store.writeCount, "Semantic match must not produce a second write");
    }

    @Test
    void preventsOverwriteOnInvalidInputChangedWellIdOrRemovedStartDate() throws Exception {
        var store = new InMemoryWellStore();
        WellProfile full = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        Clock t1 = Clock.fixed(Instant.parse("2026-12-22T06:00:00Z"), ZoneOffset.UTC);
        WellImporter.importProfile(store, full, t1);
        assertEquals(1, store.writeCount);

        // Invalid profile (empty states)
        assertThrows(WellException.class, () ->
                WellImporter.importProfile(store, new WellProfile(1, full.wellId(), List.of()), t1));
        assertEquals(1, store.writeCount);

        // Changed wellId
        assertEquals("WELL_ID_MISMATCH:brunnenId", assertThrows(WellException.class, () ->
                WellImporter.importProfile(store, new WellProfile(1, "OTHER-WELL", full.states()), t1)).getMessage());
        assertEquals(1, store.writeCount);

        // Removed first start date
        assertEquals("REMOVED_START_DATE:gueltigAb", assertThrows(WellException.class, () ->
                WellImporter.importProfile(store, new WellProfile(1, full.wellId(), List.of(full.states().get(1))), t1))
                .getMessage());
        assertEquals(1, store.writeCount);
    }

    @Test
    void recordsRevisionWithUtcTimestampAndKeepsLaterPhaseUnchanged() throws Exception {
        var store = new InMemoryWellStore();
        WellProfile original = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        Instant utc1 = Instant.parse("2026-12-22T06:00:00Z");
        var r1 = WellImporter.importProfile(store, original, Clock.fixed(utc1, ZoneOffset.UTC));
        assertEquals("v1", r1.versionId());

        // Correct only phase 1 depth from 7.0 to 7.25 and update reason
        var p1 = original.states().get(0);
        var correctedP1 = new WellProfile.WellState(
                p1.validFrom(), "Korrektur Altbestand nach Auslotung", p1.constructionType(), p1.material(),
                p1.measuringPointId(), p1.measuringPointDescription(),
                WellMeasure.measured(new BigDecimal("7.25")),
                p1.pumpTop(), p1.suctionTop(), p1.innerDiameter(),
                p1.elevation(), p1.heightAboveGround(), p1.location()
        );
        var p2 = original.states().get(1);
        var corrected = new WellProfile(1, original.wellId(), List.of(correctedP1, p2));

        Instant utc2 = Instant.parse("2026-12-22T08:15:30Z");
        var r2 = WellImporter.importProfile(store, corrected, Clock.fixed(utc2, ZoneOffset.UTC));
        assertEquals(WellImporter.ChangeKind.UPDATED, r2.kind());
        assertEquals("v2", r2.versionId());
        assertEquals(1, r2.preview().periods().size());
        assertEquals(LocalDate.of(2030, 1, 1), r2.preview().periods().getFirst().validFrom());
        assertEquals("MODIFIED", r2.preview().periods().getFirst().changeType());

        var v1 = store.readVersion("v1").orElseThrow();
        var v2 = store.readVersion("v2").orElseThrow();
        assertEquals(utc1, v1.revision().recordedAt());
        assertEquals(utc2, v2.revision().recordedAt());
        assertEquals(0, new BigDecimal("7.0").compareTo(v1.revision().profile().states().get(0).depth().min()));
        assertEquals(0, new BigDecimal("7.25").compareTo(v2.revision().profile().states().get(0).depth().min()));
        assertEquals("Korrektur Altbestand nach Auslotung", v2.revision().profile().states().get(0).reason());
        assertTrue(v1.revision().profile().states().get(1).semanticallyEquals(
                v2.revision().profile().states().get(1)), "Later construction phase must stay unchanged");
    }
}
