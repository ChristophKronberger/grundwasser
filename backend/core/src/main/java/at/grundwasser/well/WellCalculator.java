package at.grundwasser.well;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes water column, pump/suction covers (cm), and geometric cylinder volume (liters)
 * with uncertainty propagation.
 */
public final class WellCalculator {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO_FIFTY_PI = BigDecimal.valueOf(Math.PI).multiply(new BigDecimal("250"));

    private WellCalculator() {}

    public record Calculation(
            WellMeasure waterColumnCm,
            WellMeasure pumpCoverCm,
            WellMeasure suctionCoverCm,
            WellMeasure volumeLiters,
            String contradictionCode,
            List<String> warnings
    ) {
        public boolean hasContradiction() {
            return contradictionCode != null;
        }
    }

    public static Calculation calculate(WellProfile.WellState state, BigDecimal readingMeters) {
        if (state == null) throw new WellException("MISSING_STATE");
        if (readingMeters == null) throw new WellException("MISSING_READING");

        List<String> warnings = new ArrayList<>();
        WellMeasure depth = state.depth();

        if (readingMeters.compareTo(BigDecimal.ZERO) < 0) {
            return contradiction("CONTRADICTION_NEGATIVE_READING", warnings);
        }
        if (readingMeters.compareTo(depth.max()) > 0) {
            return contradiction("CONTRADICTION_EXCEEDS_DEPTH", warnings);
        }

        WellMeasure waterColumnMeters = differenceMeters(depth, readingMeters);
        if (waterColumnMeters.min().compareTo(BigDecimal.ZERO) < 0) {
            warnings.add("DEPTH_SPAN_OVERLAP");
            waterColumnMeters = new WellMeasure(
                    waterColumnMeters.quality(),
                    BigDecimal.ZERO,
                    waterColumnMeters.max(),
                    true
            );
        }
        WellMeasure waterColumnCm = toCentimeters(waterColumnMeters);
        WellMeasure pumpCoverCm = toCentimeters(differenceMeters(state.pumpTop(), readingMeters));
        WellMeasure suctionCoverCm = toCentimeters(differenceMeters(state.suctionTop(), readingMeters));
        WellMeasure volumeLiters = computeVolume(waterColumnMeters, state.innerDiameter());

        return new Calculation(waterColumnCm, pumpCoverCm, suctionCoverCm, volumeLiters, null, List.copyOf(warnings));
    }

    private static Calculation contradiction(String code, List<String> warnings) {
        return new Calculation(
                WellMeasure.unknown(),
                WellMeasure.unknown(),
                WellMeasure.unknown(),
                WellMeasure.unknown(),
                code,
                List.copyOf(warnings)
        );
    }

    private static WellMeasure differenceMeters(WellMeasure reference, BigDecimal readingMeters) {
        if (reference == null || reference.isUnknown()) return WellMeasure.unknown();
        BigDecimal min = reference.min().subtract(readingMeters);
        BigDecimal max = reference.max().subtract(readingMeters);
        return new WellMeasure(reference.quality(), min, max, reference.interval());
    }

    private static WellMeasure toCentimeters(WellMeasure meters) {
        if (meters == null || meters.isUnknown()) return WellMeasure.unknown();
        BigDecimal min = WellMeasure.normalizeDecimal(meters.min().multiply(HUNDRED));
        BigDecimal max = WellMeasure.normalizeDecimal(meters.max().multiply(HUNDRED));
        return new WellMeasure(meters.quality(), min, max, meters.interval());
    }

    private static WellMeasure computeVolume(WellMeasure waterColumnMeters, WellMeasure diameterMeters) {
        if (waterColumnMeters == null || waterColumnMeters.isUnknown()
                || diameterMeters == null || diameterMeters.isUnknown()) {
            return WellMeasure.unknown();
        }
        WellMeasure.Quality quality = (waterColumnMeters.isEstimated() || diameterMeters.isEstimated())
                ? WellMeasure.Quality.ESTIMATED
                : WellMeasure.Quality.MEASURED;
        boolean interval = waterColumnMeters.interval() || diameterMeters.interval();

        BigDecimal minVol = TWO_FIFTY_PI
                .multiply(diameterMeters.min().pow(2))
                .multiply(waterColumnMeters.min());
        BigDecimal maxVol = TWO_FIFTY_PI
                .multiply(diameterMeters.max().pow(2))
                .multiply(waterColumnMeters.max());

        return new WellMeasure(quality, minVol, maxVol, interval);
    }
}
