package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class WellCliTest {

    @Test
    void validatesMinimalProfileAndRejectsBrokenFileOffline(@TempDir Path dir) throws Exception {
        Path minimal = dir.resolve("well-profile.json");
        Files.writeString(minimal, WellDataModelTest.syntheticProfiles().get(0));

        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        int ok = WellCli.run(new String[]{"validate", minimal.toString()}, new PrintStream(out), new PrintStream(err));
        assertEquals(0, ok);
        assertTrue(out.toString().contains("VALID"));
        assertEquals("", err.toString());

        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "{ \"brunnenId\": \"SENSITIVE_NAME\", bad");
        var out2 = new ByteArrayOutputStream();
        var err2 = new ByteArrayOutputStream();
        int fail = WellCli.run(new String[]{"validate", broken.toString()}, new PrintStream(out2), new PrintStream(err2));
        assertEquals(1, fail);
        assertEquals("INVALID_JSON", err2.toString().trim());
        assertFalse(err2.toString().contains("SENSITIVE_NAME"));
    }

    @Test
    void rejectsMissingReferenceInCalcWithoutSavingReading(@TempDir Path dir) throws Exception {
        Path full = dir.resolve("well-profile.json");
        Files.writeString(full, WellDataModelTest.syntheticProfiles().get(1));

        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        int beforeStart = WellCli.run(
                new String[]{"calc", full.toString(), "2029-12-31", "MP-1", "6.0"},
                new PrintStream(out), new PrintStream(err));
        assertEquals(1, beforeStart);
        assertEquals("BEFORE_FIRST_STATE", err.toString().trim());

        var err2 = new ByteArrayOutputStream();
        int wrongMp = WellCli.run(
                new String[]{"calc", full.toString(), "2032-03-01", "MP-1", "6.0"},
                new PrintStream(new ByteArrayOutputStream()), new PrintStream(err2));
        assertEquals(1, wrongMp);
        assertEquals("MEASURING_POINT_MISMATCH", err2.toString().trim());
        assertEquals(1, Files.list(dir).count(), "Only test profile file expected; reading must not be persisted");
    }

    @Test
    void reproducesEstimated100CmBeforeAnd200CmAfterRebuild(@TempDir Path dir) throws Exception {
        Path full = dir.resolve("well-profile.json");
        Files.writeString(full, WellDataModelTest.syntheticProfiles().get(1));

        var beforeOut = new ByteArrayOutputStream();
        int rc1 = WellCli.run(
                new String[]{"calc", full.toString(), "2032-02-29", "MP-1", "6.0"},
                new PrintStream(beforeOut), new PrintStream(new ByteArrayOutputStream()));
        assertEquals(0, rc1);
        String text1 = beforeOut.toString();
        assertTrue(text1.contains("Zustand ab: 2030-01-01"));
        assertTrue(text1.contains("Messpunkt: MP-1"));
        assertTrue(text1.contains("Wassersäule: geschätzt 100 cm"));
        assertTrue(text1.contains("Ansaugüberdeckung: geschätzt -10 bis 20 cm"));
        assertTrue(text1.contains("Volumen: geschätzt 785 Liter"));

        var afterOut = new ByteArrayOutputStream();
        int rc2 = WellCli.run(
                new String[]{"calc", full.toString(), "2032-03-01", "MP-2", "6.0"},
                new PrintStream(afterOut), new PrintStream(new ByteArrayOutputStream()));
        assertEquals(0, rc2);
        String text2 = afterOut.toString();
        assertTrue(text2.contains("Zustand ab: 2032-03-01"));
        assertTrue(text2.contains("Messpunkt: MP-2"));
        assertTrue(text2.contains("Wassersäule: gemessen 200 cm"));
        assertTrue(text2.contains("Volumen: gemessen 1571 Liter"));
    }

    @Test
    void importShowsPreviewBeforeWriteAndSkipsAwsOnInvalidFile(@TempDir Path dir) throws Exception {
        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "{ \"brunnenId\": \"LEAK_TEST\", invalid");

        var events = new ArrayList<String>();
        WellStore trackingStore = new WellStore() {
            final WellImporterTest.InMemoryWellStore delegate = new WellImporterTest.InMemoryWellStore();

            @Override
            public Optional<StoredWell> readCurrent() {
                events.add("readCurrent");
                return delegate.readCurrent();
            }

            @Override
            public Optional<StoredWell> readVersion(String versionId) {
                return delegate.readVersion(versionId);
            }

            @Override
            public List<VersionInfo> listVersions() {
                return delegate.listVersions();
            }

            @Override
            public String writeIfAbsent(WellJson.WellRevision revision) {
                events.add("writeIfAbsent");
                return delegate.writeIfAbsent(revision);
            }

            @Override
            public String writeIfMatch(WellJson.WellRevision revision, String expectedETag) {
                events.add("writeIfMatch");
                return delegate.writeIfMatch(revision, expectedETag);
            }
        };

        var errBroken = new ByteArrayOutputStream();
        int badRc = WellCli.run(
                new String[]{"import", broken.toString()},
                new PrintStream(new ByteArrayOutputStream()),
                new PrintStream(errBroken),
                () -> {
                    events.add("connectStore");
                    return trackingStore;
                },
                Clock.fixed(Instant.parse("2026-12-22T06:00:00Z"), ZoneOffset.UTC));
        assertEquals(1, badRc);
        assertEquals("INVALID_JSON", errBroken.toString().trim());
        assertFalse(errBroken.toString().contains("LEAK_TEST"));
        assertTrue(events.isEmpty(), "Invalid file must not trigger any AWS store calls");

        Path valid = dir.resolve("valid.json");
        Files.writeString(valid, WellDataModelTest.syntheticProfiles().get(1));
        var out = new ByteArrayOutputStream();
        int okRc = WellCli.run(
                new String[]{"import", valid.toString()},
                new PrintStream(out) {
                    @Override
                    public void println(String x) {
                        if (x != null && x.startsWith("PREVIEW:")) events.add("previewPrinted");
                        super.println(x);
                    }
                },
                new PrintStream(new ByteArrayOutputStream()),
                () -> trackingStore,
                Clock.fixed(Instant.parse("2026-12-22T06:00:00Z"), ZoneOffset.UTC));
        assertEquals(0, okRc);
        assertEquals(List.of("readCurrent", "previewPrinted", "writeIfAbsent"), events);
        assertTrue(out.toString().contains("ADDED 2030-01-01"));
        assertTrue(out.toString().contains("ADDED 2032-03-01"));
    }
}
