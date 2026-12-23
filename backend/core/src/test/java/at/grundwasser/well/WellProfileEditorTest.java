package at.grundwasser.well;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;

class WellProfileEditorTest {
    private static WellJson.EditRequest edit(String action, String date, String quality, int depth) {
        return WellJson.parseEditRequest("""
                {"action":"%s","phase":{"gueltigAb":"%s","grund":"Testgrund","bauart":"Schacht",
                "messpunktBeschreibung":"Testmesspunkt","tiefe":{"qualitaet":"%s","wert":%d}}}
                """.formatted(action, date, quality, depth));
    }

    @Test
    void createsAndAddsEarlierPhaseThenCorrectsWithoutUnneededRevision() {
        var store = new WellImporterTest.InMemoryWellStore();
        var clock = Clock.fixed(Instant.parse("2032-03-01T10:00:00Z"), ZoneOffset.UTC);
        var created = WellProfileEditor.change(store.readCurrent(), edit("create", "2032-03-01", "gemessen", 8));
        assertTrue(created.states().getFirst().pumpTop().isUnknown());
        WellImporter.importProfile(store, created, clock);
        var previous = WellProfileEditor.change(store.readCurrent(), edit("add", "2030-01-01", "geschaetzt", 7));
        assertEquals(created.wellId(), previous.wellId());
        assertEquals(created.states().getFirst().measuringPointId(), previous.states().getFirst().measuringPointId());
        assertEquals(created.states().getFirst(), previous.states().getLast());
        var timeline = new WellTimeline(previous);
        assertTrue(timeline.select(java.time.LocalDate.parse("2032-02-29")).state().depth().isEstimated());
        assertFalse(timeline.select(java.time.LocalDate.parse("2032-03-01")).state().depth().isEstimated());
        WellImporter.importProfile(store, previous, clock);
        var corrected = WellProfileEditor.change(store.readCurrent(), edit("correct", "2030-01-01", "gemessen", 7));
        WellImporter.importProfile(store, corrected, clock);
        assertEquals(3, store.writeCount);
        var unchanged = WellProfileEditor.change(store.readCurrent(), edit("correct", "2030-01-01", "gemessen", 7));
        assertEquals(WellImporter.ChangeKind.UNCHANGED, WellImporter.importProfile(store, unchanged, clock).kind());
        assertEquals(3, store.writeCount);
        assertEquals(created.states().getFirst(), corrected.states().getLast());
    }

    @Test
    void correctsOnlyEditableFieldsOfExistingProfile() throws Exception {
        var profile = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        var store = new WellImporterTest.InMemoryWellStore();
        var clock = Clock.systemUTC();
        WellImporter.importProfile(store, profile, clock);
        var corrected = WellProfileEditor.change(store.readCurrent(), edit("correct", "2032-03-01", "gemessen", 8));
        var oldPhase = profile.normalized().states().getLast();
        var newPhase = corrected.states().getLast();
        assertEquals(oldPhase.location(), newPhase.location());
        assertEquals(oldPhase.elevation(), newPhase.elevation());
        assertEquals(oldPhase.heightAboveGround(), newPhase.heightAboveGround());
        assertEquals(oldPhase.measuringPointId(), newPhase.measuringPointId());
        assertEquals(profile.normalized().states().getFirst(), corrected.states().getFirst());
        assertEquals("DUPLICATE_DATE", assertThrows(WellException.class,
                () -> WellProfileEditor.change(store.readCurrent(), edit("add", "2032-03-01", "gemessen", 8))).code());
    }

    @Test
    void exposesOnlyEditableFieldsAndSelectsCurrentPhaseInVienna() throws Exception {
        var profile = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(1));
        var mapper = new ObjectMapper();
        var before = Clock.fixed(Instant.parse("2029-12-30T23:00:00Z"), ZoneOffset.UTC);
        assertTrue(mapper.readTree(WellJson.writeEditableProfile(profile, before))
                .get("aktuellGueltigAb").isNull());
        var first = Clock.fixed(Instant.parse("2032-02-29T22:59:59Z"), ZoneOffset.UTC);
        var second = Clock.fixed(Instant.parse("2032-02-29T23:00:00Z"), ZoneOffset.UTC);
        assertEquals("2030-01-01", WellProfileEditor.currentDate(profile, first).toString());
        var view = mapper.readTree(WellJson.writeEditableProfile(profile, second));
        assertEquals("2032-03-01", view.get("aktuellGueltigAb").asText());
        assertEquals(2, view.get("zustaende").size());
        for (var phase : view.get("zustaende")) {
            for (var field : new String[]{"standort", "seehoehe", "hoeheUeberGelaende", "messpunktId"}) {
                assertFalse(phase.has(field));
            }
        }
        assertFalse(view.has("brunnenId"));
    }
}
