package at.grundwasser.well;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Technical measurement in meters: unknown, exact measured value, or estimated value/interval.
 */
public record WellMeasure(Quality quality, BigDecimal min, BigDecimal max, boolean interval) {
    public enum Quality {
        MEASURED,
        ESTIMATED
    }

    private static final WellMeasure UNKNOWN = new WellMeasure(null, null, null, false);

    public static WellMeasure unknown() {
        return UNKNOWN;
    }

    public static WellMeasure measured(BigDecimal value) {
        return new WellMeasure(Quality.MEASURED, value, value, false);
    }

    public static WellMeasure estimated(BigDecimal value) {
        return new WellMeasure(Quality.ESTIMATED, value, value, false);
    }

    public static WellMeasure estimatedRange(BigDecimal min, BigDecimal max) {
        return new WellMeasure(Quality.ESTIMATED, min, max, true);
    }

    public boolean isUnknown() {
        return quality == null && min == null && max == null && !interval;
    }

    public boolean isKnown() {
        return !isUnknown();
    }

    public boolean isEstimated() {
        return quality == Quality.ESTIMATED;
    }

    /**
     * Compares known measures numerically regardless of BigDecimal scale (e.g. 8.0 == 8.00).
     */
    public boolean semanticallyEquals(WellMeasure other) {
        if (other == null) return isUnknown();
        if (isUnknown() && other.isUnknown()) return true;
        if (isUnknown() != other.isUnknown()) return false;
        return quality == other.quality
                && interval == other.interval
                && cmp(min, other.min)
                && cmp(max, other.max);
    }

    private static boolean cmp(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.compareTo(b) == 0;
    }

    static BigDecimal normalizeDecimal(BigDecimal d) {
        if (d == null) return null;
        BigDecimal stripped = d.stripTrailingZeros();
        return stripped.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : stripped;
    }

    WellMeasure normalized() {
        if (isUnknown()) return UNKNOWN;
        return new WellMeasure(quality, normalizeDecimal(min), normalizeDecimal(max), interval);
    }

    @Override
    public String toString() {
        if (isUnknown()) return "unknown";
        String q = Objects.toString(quality, "null");
        if (Objects.equals(min, max) && !interval) return q + "(" + min + ")";
        return q + "[" + min + ".." + max + "]";
    }
}
