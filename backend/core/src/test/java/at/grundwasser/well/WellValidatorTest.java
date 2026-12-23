package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WellValidatorTest {

    private static WellProfile minimal() throws Exception {
        return WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(0));
    }

    @Test
    void acceptsMinimalAndFullDocProfiles() throws Exception {
        for (String json : WellDataModelTest.syntheticProfiles()) {
            var result = WellValidator.validate(WellJson.parseProfile(json));
            assertNotNull(result.profile());
        }
    }

    @Test
    void rejectsEveryMissingRequiredField() throws Exception {
        WellProfile base = minimal();
        var s = base.states().getFirst();

        assertEquals("schemaVersion", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(null, base.wellId(), base.states()))).field());
        assertEquals("brunnenId", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, "  ", base.states()))).field());
        assertEquals("zustaende", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of()))).field());

        assertEquals("gueltigAb", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(null, s.reason(), s.constructionType(), null,
                                s.measuringPointId(), s.measuringPointDescription(), s.depth(),
                                null, null, null, null, null, null))))).field());
        assertEquals("grund", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(s.validFrom(), "", s.constructionType(), null,
                                s.measuringPointId(), s.measuringPointDescription(), s.depth(),
                                null, null, null, null, null, null))))).field());
        assertEquals("bauart", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(s.validFrom(), s.reason(), null, null,
                                s.measuringPointId(), s.measuringPointDescription(), s.depth(),
                                null, null, null, null, null, null))))).field());
        assertEquals("messpunktId", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                                " ", s.measuringPointDescription(), s.depth(),
                                null, null, null, null, null, null))))).field());
        assertEquals("messpunktBeschreibung", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                                s.measuringPointId(), null, s.depth(),
                                null, null, null, null, null, null))))).field());
        assertEquals("tiefe", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(
                        new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                                s.measuringPointId(), s.measuringPointDescription(), WellMeasure.unknown(),
                                null, null, null, null, null, null))))).field());
    }

    @Test
    void rejectsZeroOrNegativeDepthAndDiameter() throws Exception {
        WellProfile base = minimal();
        var s = base.states().getFirst();

        for (String bad : List.of("0", "-1.5")) {
            WellMeasure badMeasure = WellMeasure.measured(new BigDecimal(bad));
            var badDepth = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                    s.measuringPointId(), s.measuringPointDescription(), badMeasure,
                    null, null, null, null, null, null);
            var ex1 = assertThrows(WellException.class,
                    () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(badDepth))));
            assertEquals("INVALID_POSITIVE:tiefe", ex1.getMessage());

            var badDia = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                    s.measuringPointId(), s.measuringPointDescription(), s.depth(),
                    null, null, badMeasure, null, null, null);
            var ex2 = assertThrows(WellException.class,
                    () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(badDia))));
            assertEquals("INVALID_POSITIVE:innendurchmesser", ex2.getMessage());
        }
    }

    @Test
    void validatesEstimationBounds() throws Exception {
        WellProfile base = minimal();
        var s = base.states().getFirst();

        var ordered = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(),
                WellMeasure.estimatedRange(new BigDecimal("7.5"), new BigDecimal("8.5")),
                null, null, null, null, null, null);
        assertDoesNotThrow(() -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(ordered))));

        var swapped = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(),
                WellMeasure.estimatedRange(new BigDecimal("8.5"), new BigDecimal("7.5")),
                null, null, null, null, null, null);
        assertEquals("INVALID_RANGE:tiefe", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(swapped)))).getMessage());

        String missingMaxJson = """
                {
                  "schemaVersion": 1,
                  "brunnenId": "TEST-1",
                  "zustaende": [{
                    "gueltigAb": "2030-01-01",
                    "grund": "Erstaufnahme",
                    "bauart": "Schachtbrunnen",
                    "messpunktId": "MP-1",
                    "messpunktBeschreibung": "Deckel",
                    "tiefe": { "qualitaet": "geschaetzt", "min": 7.5 }
                  }]
                }
                """;
        assertEquals("INCOMPLETE_RANGE:tiefe", assertThrows(WellException.class,
                () -> WellValidator.validate(WellJson.parseProfile(missingMaxJson))).getMessage());
    }

    @Test
    void checksPumpSuctionDepthOrderingAndPartialOverlap() throws Exception {
        WellProfile base = minimal();
        var s = base.states().getFirst();

        // Missing pump -> valid without ordering warnings
        var noPump = WellValidator.validate(base);
        assertTrue(noPump.warnings().isEmpty());

        // Suction definitely below bottom -> fails
        var suctionBelow = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(), WellMeasure.measured(new BigDecimal("7.0")),
                WellMeasure.measured(new BigDecimal("6.0")), WellMeasure.measured(new BigDecimal("7.2")),
                null, null, null, null);
        assertEquals("INVALID_ORDER:ansaugkante", assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(suctionBelow)))).getMessage());

        // Partial overlap -> valid with warning
        var partialOverlap = new WellProfile.WellState(s.validFrom(), s.reason(), s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(),
                WellMeasure.estimatedRange(new BigDecimal("6.8"), new BigDecimal("7.4")),
                WellMeasure.measured(new BigDecimal("6.0")),
                WellMeasure.estimatedRange(new BigDecimal("6.5"), new BigDecimal("7.1")),
                null, null, null, null);
        var res = WellValidator.validate(new WellProfile(1, base.wellId(), List.of(partialOverlap)));
        assertTrue(res.warnings().contains("PARTIAL_ORDER_OVERLAP:ansaugkante"));
    }

    @Test
    void rejectsNonAdjacentDuplicateStartDates() throws Exception {
        WellProfile base = minimal();
        var s = base.states().getFirst();
        var s1 = s;
        var s2 = new WellProfile.WellState(LocalDate.of(2031, 6, 1), "Zwischenstand", s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(), s.depth(), null, null, null, null, null, null);
        var s3 = new WellProfile.WellState(s.validFrom(), "Duplikat", s.constructionType(), null,
                s.measuringPointId(), s.measuringPointDescription(), s.depth(), null, null, null, null, null, null);

        var ex = assertThrows(WellException.class,
                () -> WellValidator.validate(new WellProfile(1, base.wellId(), List.of(s1, s2, s3))));
        assertEquals("DUPLICATE_DATE:gueltigAb", ex.getMessage());
    }

    @Test
    void errorMessagesContainNoRawValuesOrMarkers() {
        String marker = "SECRET_MARKER_48_14_WELL";
        String brokenJson = "{ \"brunnenId\": \"" + marker + "\", broken ";
        var ex1 = assertThrows(WellException.class, () -> WellJson.parseProfile(brokenJson));
        assertFalse(ex1.getMessage().contains(marker));
        assertEquals("INVALID_JSON", ex1.getMessage());

        String invalidValueJson = """
                {
                  "schemaVersion": 1,
                  "brunnenId": "SECRET_MARKER_WELL",
                  "zustaende": [{
                    "gueltigAb": "SECRET_MARKER_DATE",
                    "grund": "SECRET_MARKER_REASON",
                    "bauart": "Schachtbrunnen",
                    "messpunktId": "MP-1",
                    "messpunktBeschreibung": "Deckel",
                    "tiefe": { "qualitaet": "gemessen", "wert": -99.123 }
                  }]
                }
                """;
        var ex2 = assertThrows(WellException.class, () -> WellJson.parseProfile(invalidValueJson));
        assertFalse(ex2.getMessage().contains("SECRET_MARKER"));
        assertEquals("INVALID_DATE:gueltigAb", ex2.getMessage());

        var badDepthProfile = new WellProfile(1, marker, List.of(
                new WellProfile.WellState(LocalDate.of(2030, 1, 1), marker, "Schachtbrunnen", null,
                        "MP-1", marker, WellMeasure.measured(new BigDecimal("-99.123")),
                        null, null, null, null, null, null)));
        var ex3 = assertThrows(WellException.class, () -> WellValidator.validate(badDepthProfile));
        assertFalse(ex3.getMessage().contains(marker));
        assertFalse(ex3.getMessage().contains("-99.123"));
        assertEquals("INVALID_POSITIVE:tiefe", ex3.getMessage());
    }
}
