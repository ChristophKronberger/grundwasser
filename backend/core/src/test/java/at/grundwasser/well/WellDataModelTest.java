package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WellDataModelTest {
    static List<String> syntheticProfiles() throws Exception {
        return List.of(fixture("minimal"), fixture("full"));
    }

    private static String fixture(String name) throws Exception {
        try (var stream = WellDataModelTest.class.getResourceAsStream("/synthetic-" + name + ".json")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void parsesMinimalAndFullExamples() throws Exception {
        List<String> blocks = syntheticProfiles();
        WellProfile minimal = WellJson.parseProfile(blocks.get(0));
        assertEquals(1, minimal.schemaVersion());
        assertEquals("TEST-BRUNNEN-1", minimal.wellId());
        assertEquals(1, minimal.states().size());
        var minState = minimal.states().getFirst();
        assertEquals(LocalDate.of(2030, 1, 1), minState.validFrom());
        assertEquals("Schachtbrunnen", minState.constructionType());
        assertEquals("MP-1", minState.measuringPointId());
        assertEquals(0, new BigDecimal("8").compareTo(minState.depth().min()));
        assertTrue(minState.pumpTop().isUnknown());
        assertTrue(minState.suctionTop().isUnknown());
        assertTrue(minState.innerDiameter().isUnknown());
        assertNull(minState.material());
        assertNull(minState.elevation());
        assertTrue(minState.heightAboveGround().isUnknown());
        assertNull(minState.location());

        WellProfile full = WellJson.parseProfile(blocks.get(1));
        assertEquals(1, full.schemaVersion());
        assertEquals(2, full.states().size());
        var phase1 = full.states().get(0);
        var phase2 = full.states().get(1);
        assertEquals("MP-1", phase1.measuringPointId());
        assertEquals("MP-2", phase2.measuringPointId());
        assertEquals("Erstaufnahme vor Umbau", phase1.reason());
        assertEquals("Umbau und Nachmessung", phase2.reason());
        assertTrue(phase1.suctionTop().isEstimated());
        assertTrue(phase1.suctionTop().interval());
        assertEquals(0, new BigDecimal("5.9").compareTo(phase1.suctionTop().min()));
        assertEquals(0, new BigDecimal("6.2").compareTo(phase1.suctionTop().max()));
        assertNotNull(phase2.elevation());
        assertEquals("m ü.A.", phase2.elevation().reference());
        assertNotNull(phase2.location());
        assertEquals("WGS84", phase2.location().reference());
    }

    @Test
    void distinguishesUnknownFromZeroMeters() {
        WellMeasure unknown = WellMeasure.unknown();
        WellMeasure zero = WellMeasure.measured(BigDecimal.ZERO);
        WellMeasure estimatedZero = WellMeasure.estimated(new BigDecimal("0.0"));

        assertTrue(unknown.isUnknown());
        assertFalse(unknown.isKnown());
        assertFalse(zero.isUnknown());
        assertTrue(zero.isKnown());
        assertFalse(unknown.semanticallyEquals(zero));
        assertFalse(unknown.semanticallyEquals(estimatedZero));
        assertEquals(0, BigDecimal.ZERO.compareTo(zero.min()));
    }

    @Test
    void modelsTwoStatesWithOwnMeasuringPointsAndReasons() {
        var s1 = new WellProfile.WellState(
                LocalDate.of(2030, 1, 1), "Erstaufnahme", "Schachtbrunnen", null,
                "MP-A", "Alter Deckel", WellMeasure.estimated(new BigDecimal("7.0")),
                WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.unknown(),
                null, WellMeasure.unknown(), null
        );
        var s2 = new WellProfile.WellState(
                LocalDate.of(2032, 3, 1), "Umbau", "Schachtbrunnen", "Beton",
                "MP-B", "Neuer Deckel", WellMeasure.measured(new BigDecimal("8.0")),
                WellMeasure.measured(new BigDecimal("6.5")),
                WellMeasure.measured(new BigDecimal("6.8")),
                WellMeasure.measured(new BigDecimal("1.0")),
                null, WellMeasure.unknown(), null
        );
        var profile = new WellProfile(1, "TEST-BRUNNEN-2", List.of(s1, s2));
        assertEquals(2, profile.states().size());
        assertNotEquals(profile.states().get(0).measuringPointId(), profile.states().get(1).measuringPointId());
        assertNotEquals(profile.states().get(0).reason(), profile.states().get(1).reason());
    }

    @Test
    void treatsMissingAndExplicitlyEmptyOptionalFieldsEqually() throws Exception {
        String minimal = syntheticProfiles().get(0);
        String withNulls = """
                {
                  "schemaVersion": 1,
                  "brunnenId": "TEST-BRUNNEN-1",
                  "zustaende": [
                    {
                      "gueltigAb": "2030-01-01",
                      "grund": "Erstaufnahme",
                      "bauart": "Schachtbrunnen",
                      "material": null,
                      "messpunktId": "MP-1",
                      "messpunktBeschreibung": "Oberkante Schachtring Nord",
                      "tiefe": { "qualitaet": "gemessen", "wert": 8.00 },
                      "pumpenoberkante": null,
                      "ansaugkante": {},
                      "innendurchmesser": null,
                      "seehoehe": null,
                      "hoeheUeberGelaende": null,
                      "standort": null
                    }
                  ]
                }
                """;
        WellProfile a = WellJson.parseProfile(minimal);
        WellProfile b = WellJson.parseProfile(withNulls);
        assertTrue(a.semanticallyEquals(b));
        assertTrue(WellJson.parseProfile(WellJson.writeProfile(b)).semanticallyEquals(a));
    }
}
