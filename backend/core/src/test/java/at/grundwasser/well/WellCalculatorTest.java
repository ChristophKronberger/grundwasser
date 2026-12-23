package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class WellCalculatorTest {

    private static WellProfile.WellState state(
            WellMeasure depth,
            WellMeasure pumpTop,
            WellMeasure suctionTop,
            WellMeasure diameter
    ) {
        return new WellProfile.WellState(
                LocalDate.of(2032, 3, 1), "Test", "Schachtbrunnen", null,
                "MP-1", "Deckel", depth, pumpTop, suctionTop, diameter,
                null, WellMeasure.unknown(), null
        );
    }

    @Test
    void computesWaterColumnForSixAndEightMeterReadings() {
        var s = state(WellMeasure.measured(new BigDecimal("8.0")), WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.unknown());

        var c6 = WellCalculator.calculate(s, new BigDecimal("6.0"));
        assertFalse(c6.hasContradiction());
        assertEquals(0, new BigDecimal("200").compareTo(c6.waterColumnCm().min()));
        assertEquals(WellMeasure.Quality.MEASURED, c6.waterColumnCm().quality());
        assertTrue(c6.pumpCoverCm().isUnknown());
        assertTrue(c6.suctionCoverCm().isUnknown());

        var c8 = WellCalculator.calculate(s, new BigDecimal("8.0"));
        assertEquals(0, BigDecimal.ZERO.compareTo(c8.waterColumnCm().min()));
        assertTrue(c8.pumpCoverCm().isUnknown());
        assertTrue(c8.suctionCoverCm().isUnknown());
    }

    @Test
    void computesSignedPumpAndSuctionCoversSeparatelyWithEstimates() {
        // BK-07: reading 6m, pumpTop 5.7m -> -30 cm, suctionTop [5.9, 6.2] -> [-10, +20] cm
        var s = state(
                WellMeasure.measured(new BigDecimal("8.0")),
                WellMeasure.measured(new BigDecimal("5.7")),
                WellMeasure.estimatedRange(new BigDecimal("5.9"), new BigDecimal("6.2")),
                WellMeasure.unknown()
        );
        var calc = WellCalculator.calculate(s, new BigDecimal("6.0"));
        assertEquals(0, new BigDecimal("-30").compareTo(calc.pumpCoverCm().min()));
        assertEquals(WellMeasure.Quality.MEASURED, calc.pumpCoverCm().quality());

        assertTrue(calc.suctionCoverCm().isEstimated());
        assertTrue(calc.suctionCoverCm().interval());
        assertEquals(0, new BigDecimal("-10").compareTo(calc.suctionCoverCm().min()));
        assertEquals(0, new BigDecimal("20").compareTo(calc.suctionCoverCm().max()));

        // Positive pump cover when reading < pumpTop, missing suction leaves pump/water column intact
        var sNoSuction = state(
                WellMeasure.estimated(new BigDecimal("7.0")),
                WellMeasure.measured(new BigDecimal("6.5")),
                WellMeasure.unknown(),
                WellMeasure.unknown()
        );
        var calc2 = WellCalculator.calculate(sNoSuction, new BigDecimal("6.0"));
        assertEquals(WellMeasure.Quality.ESTIMATED, calc2.waterColumnCm().quality());
        assertEquals(0, new BigDecimal("100").compareTo(calc2.waterColumnCm().min()));
        assertEquals(0, new BigDecimal("50").compareTo(calc2.pumpCoverCm().min()));
        assertTrue(calc2.suctionCoverCm().isUnknown());
    }

    @Test
    void handlesContradictionsAndPartialDepthSpanOverlap() {
        var s = state(WellMeasure.measured(new BigDecimal("8.0")), WellMeasure.unknown(), WellMeasure.unknown(),
                WellMeasure.measured(new BigDecimal("1.0")));

        var neg = WellCalculator.calculate(s, new BigDecimal("-0.1"));
        assertTrue(neg.hasContradiction());
        assertEquals("CONTRADICTION_NEGATIVE_READING", neg.contradictionCode());
        assertTrue(neg.waterColumnCm().isUnknown());
        assertTrue(neg.volumeLiters().isUnknown());

        var tooDeep = WellCalculator.calculate(s, new BigDecimal("8.5"));
        assertTrue(tooDeep.hasContradiction());
        assertEquals("CONTRADICTION_EXCEEDS_DEPTH", tooDeep.contradictionCode());
        assertTrue(tooDeep.waterColumnCm().isUnknown());
        assertTrue(tooDeep.volumeLiters().isUnknown());

        // Depth span [7.5, 8.5] with reading 8.0 -> lower bound clamped to 0 cm with warning
        var spanState = state(WellMeasure.estimatedRange(new BigDecimal("7.5"), new BigDecimal("8.5")),
                WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.unknown());
        var overlap = WellCalculator.calculate(spanState, new BigDecimal("8.0"));
        assertFalse(overlap.hasContradiction());
        assertTrue(overlap.warnings().contains("DEPTH_SPAN_OVERLAP"));
        assertEquals(0, BigDecimal.ZERO.compareTo(overlap.waterColumnCm().min()));
        assertEquals(0, new BigDecimal("50").compareTo(overlap.waterColumnCm().max()));
    }

    @Test
    void computesCylinderVolumeWithUncertaintyAndSkipsWhenUnknownOrContradicted() {
        // BK-10: 100 cm water column, 1 m diameter -> 785 liters rounded
        var sExact = state(WellMeasure.measured(new BigDecimal("7.0")), WellMeasure.unknown(), WellMeasure.unknown(),
                WellMeasure.measured(new BigDecimal("1.0")));
        var calcExact = WellCalculator.calculate(sExact, new BigDecimal("6.0"));
        assertEquals(WellMeasure.Quality.MEASURED, calcExact.volumeLiters().quality());
        assertEquals(0, new BigDecimal("785").compareTo(calcExact.volumeLiters().min().setScale(0, RoundingMode.HALF_UP)));

        // Estimated depth [7.0, 7.2] -> water column [1.0, 1.2] m -> [785, 942] liters
        var sEst = state(WellMeasure.estimatedRange(new BigDecimal("7.0"), new BigDecimal("7.2")),
                WellMeasure.unknown(), WellMeasure.unknown(), WellMeasure.measured(new BigDecimal("1.0")));
        var calcEst = WellCalculator.calculate(sEst, new BigDecimal("6.0"));
        assertTrue(calcEst.volumeLiters().isEstimated());
        assertTrue(calcEst.volumeLiters().interval());
        assertEquals(0, new BigDecimal("785").compareTo(calcEst.volumeLiters().min().setScale(0, RoundingMode.HALF_UP)));
        assertEquals(0, new BigDecimal("942").compareTo(calcEst.volumeLiters().max().setScale(0, RoundingMode.HALF_UP)));

        // Unknown diameter -> unknown volume
        var sNoDia = state(WellMeasure.measured(new BigDecimal("7.0")), WellMeasure.unknown(), WellMeasure.unknown(),
                WellMeasure.unknown());
        assertTrue(WellCalculator.calculate(sNoDia, new BigDecimal("6.0")).volumeLiters().isUnknown());
    }
}
