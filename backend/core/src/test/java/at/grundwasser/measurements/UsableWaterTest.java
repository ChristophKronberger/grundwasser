package at.grundwasser.measurements;

import at.grundwasser.well.WellMeasure;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class UsableWaterTest {
    @Test void clampsValuesAndBothRangeBounds() {
        assertMeasure(WellMeasure.measured(new BigDecimal("60")), UsableWater.fromSuctionCoverCm(WellMeasure.measured(new BigDecimal("60"))));
        assertMeasure(WellMeasure.measured(BigDecimal.ZERO), UsableWater.fromSuctionCoverCm(WellMeasure.measured(BigDecimal.ZERO)));
        assertMeasure(WellMeasure.measured(BigDecimal.ZERO), UsableWater.fromSuctionCoverCm(WellMeasure.measured(new BigDecimal("-15"))));
        assertMeasure(WellMeasure.estimatedRange(BigDecimal.ZERO, new BigDecimal("20")), UsableWater.fromSuctionCoverCm(WellMeasure.estimatedRange(new BigDecimal("-10"), new BigDecimal("20"))));
        assertMeasure(WellMeasure.estimatedRange(BigDecimal.ZERO, BigDecimal.ZERO), UsableWater.fromSuctionCoverCm(WellMeasure.estimatedRange(new BigDecimal("-20"), new BigDecimal("-1"))));
    }

    @Test void preservesUnknownSeparatelyFromMeasuredZero() {
        assertTrue(UsableWater.fromSuctionCoverCm(WellMeasure.unknown()).isUnknown());
        assertMeasure(WellMeasure.measured(BigDecimal.ZERO), UsableWater.fromSuctionCoverCm(WellMeasure.measured(BigDecimal.ZERO)));
    }

    private static void assertMeasure(WellMeasure expected, WellMeasure actual) {
        assertTrue(expected.semanticallyEquals(actual), () -> "expected " + expected + " but got " + actual);
    }
}
