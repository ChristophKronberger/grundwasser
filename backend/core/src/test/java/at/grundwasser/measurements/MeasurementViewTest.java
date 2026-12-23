package at.grundwasser.measurements;

import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellProfile;
import at.grundwasser.well.WellTimeline;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MeasurementViewTest {
    private static final LocalDate DAY = LocalDate.of(2032, 3, 1);
    private static final BigDecimal READING = new BigDecimal("6.20");
    private static final WellMeasure INTAKE = WellMeasure.measured(new BigDecimal("6.80"));
    private static final WellMeasure RANGE = WellMeasure.estimatedRange(
            new BigDecimal("6.10"), new BigDecimal("6.40"));

    private static WellProfile.WellState phase(LocalDate date, String point, WellMeasure suction) {
        return new WellProfile.WellState(date, "Test", "Schachtbrunnen", null, point, "Kante",
                WellMeasure.estimated(new BigDecimal("8")), null, suction, null, null, null, null);
    }

    private static WellTimeline timeline(WellProfile.WellState... states) {
        return new WellTimeline(new WellProfile(1, "TEST", List.of(states)));
    }

    @Test void appliesPhaseOnEffectiveDateAndSeparatesQualities() {
        var profile = timeline(phase(DAY, "A", INTAKE), phase(DAY.minusYears(1), "A", RANGE));
        var before = MeasurementView.calculate(profile, DAY.minusDays(1), READING);
        var after = MeasurementView.calculate(profile, DAY, READING);
        assertTrue(before.usableCm().semanticallyEquals(WellMeasure.estimatedRange(BigDecimal.ZERO, BigDecimal.valueOf(20))));
        assertTrue(after.usableCm().semanticallyEquals(WellMeasure.measured(BigDecimal.valueOf(60))));
        assertTrue(after.waterCm().isEstimated());
        assertNull(after.reasonCode());
    }

    @Test void distinguishesUnavailableResultsWithoutLosingReading() {
        var profile = timeline(phase(DAY, "A", null));
        var missing = MeasurementView.calculate(null, DAY, READING);
        var early = MeasurementView.calculate(profile, DAY.minusDays(1), READING);
        var noIntake = MeasurementView.calculate(profile, DAY, READING);
        assertEquals("MISSING_PROFILE", missing.reasonCode());
        assertEquals("BEFORE_FIRST_STATE", early.reasonCode());
        assertEquals("MISSING_SUCTION", noIntake.reasonCode());
        assertEquals(0, noIntake.waterCm().min().compareTo(BigDecimal.valueOf(180)));
        for (var view : List.of(missing, early, noIntake)) {
            assertEquals(READING, view.depthM());
            assertTrue(view.usableCm().isUnknown());
        }
        var invalid = MeasurementView.calculate(profile, DAY, BigDecimal.TEN);
        assertEquals("CONTRADICTION_EXCEEDS_DEPTH", invalid.reasonCode());
        assertEquals(BigDecimal.TEN, invalid.depthM());
        assertTrue(invalid.usableCm().isUnknown());
    }

    @Test void comparesOnlyMatchingSingleValues() {
        var current = MeasurementView.calculate(timeline(phase(DAY, "A", INTAKE)), DAY, READING);
        assertTrue(current.changeCm(null).isUnknown());
        assertTrue(current.changeCm(previous("A", INTAKE)).semanticallyEquals(WellMeasure.measured(BigDecimal.valueOf(12))));
        var estimate = WellMeasure.estimated(new BigDecimal("6.8"));
        assertTrue(current.changeCm(previous("A", estimate)).semanticallyEquals(WellMeasure.estimated(BigDecimal.valueOf(12))));
        assertTrue(current.changeCm(previous("B", INTAKE)).isUnknown());
        assertTrue(current.changeCm(previous("A", WellMeasure.measured(BigDecimal.valueOf(7)))).isUnknown());
        assertTrue(current.changeCm(previous("A", RANGE)).isUnknown());
        assertTrue(current.changeCm(previous("A", null)).isUnknown());
    }

    private static MeasurementView previous(String point, WellMeasure suction) {
        var date = DAY.minusDays(1);
        return MeasurementView.calculate(timeline(phase(date, point, suction)), date, new BigDecimal("6.32"));
    }
}
