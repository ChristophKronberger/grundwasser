package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WellTimelineTest {

    private static WellProfile twoPhaseProfile(boolean reverseOrder) {
        var phase1 = new WellProfile.WellState(
                LocalDate.of(2030, 1, 1), "Erstaufnahme", "Schachtbrunnen", null,
                "MP-1", "Alter Schacht", WellMeasure.estimated(new BigDecimal("7.0")),
                WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.unknown(),
                null, WellMeasure.unknown(), null
        );
        var phase2 = new WellProfile.WellState(
                LocalDate.of(2032, 3, 1), "Umbau", "Schachtbrunnen", null,
                "MP-2", "Neuer Deckel", WellMeasure.measured(new BigDecimal("8.0")),
                WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.unknown(),
                null, WellMeasure.unknown(), null
        );
        var states = reverseOrder ? List.of(phase2, phase1) : List.of(phase1, phase2);
        return new WellProfile(1, "TEST-BRUNNEN", states);
    }

    @Test
    void sortsStatesIndependentlyOfInputOrder() {
        var forward = new WellTimeline(twoPhaseProfile(false));
        var reversed = new WellTimeline(twoPhaseProfile(true));
        assertEquals(forward.states(), reversed.states());
        assertEquals(LocalDate.of(2030, 1, 1), reversed.states().get(0).validFrom());
        assertEquals(LocalDate.of(2032, 3, 1), reversed.states().get(1).validFrom());
    }

    @Test
    void selectsDayBeforeOnCutoffAndAfterLastChange() {
        var timeline = new WellTimeline(twoPhaseProfile(true));

        var dayBefore = timeline.select(LocalDate.of(2032, 2, 29), "MP-1");
        assertTrue(dayBefore.isFound());
        assertEquals(0, new BigDecimal("7").compareTo(dayBefore.state().depth().min()));

        var onCutoff = timeline.select(LocalDate.of(2032, 3, 1), "MP-2");
        assertTrue(onCutoff.isFound());
        assertEquals(0, new BigDecimal("8").compareTo(onCutoff.state().depth().min()));

        var afterLast = timeline.select(LocalDate.of(2035, 8, 15), "MP-2");
        assertTrue(afterLast.isFound());
        assertEquals(0, new BigDecimal("8").compareTo(afterLast.state().depth().min()));
    }

    @Test
    void returnsReasonedEmptySelectionBeforeFirstState() {
        var timeline = new WellTimeline(twoPhaseProfile(false));
        var before = timeline.select(LocalDate.of(2029, 12, 31), "MP-1");
        assertFalse(before.isFound());
        assertEquals("BEFORE_FIRST_STATE", before.reasonCode());
    }

    @Test
    void rejectsMeasuringPointIdBelongingToAnotherPeriod() {
        var timeline = new WellTimeline(twoPhaseProfile(false));
        var wrongOnNewDate = timeline.select(LocalDate.of(2032, 3, 1), "MP-1");
        assertFalse(wrongOnNewDate.isFound());
        assertEquals("MEASURING_POINT_MISMATCH", wrongOnNewDate.reasonCode());

        var wrongOnOldDate = timeline.select(LocalDate.of(2031, 5, 1), "MP-2");
        assertFalse(wrongOnOldDate.isFound());
        assertEquals("MEASURING_POINT_MISMATCH", wrongOnOldDate.reasonCode());
    }
}
