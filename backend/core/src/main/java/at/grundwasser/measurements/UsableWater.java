package at.grundwasser.measurements;

import at.grundwasser.well.WellMeasure;

import java.math.BigDecimal;

/** Normalizes suction cover to usable water depth, which cannot be negative. */
final class UsableWater {
    private UsableWater() {}

    static WellMeasure fromSuctionCoverCm(WellMeasure cover) {
        if (cover == null || cover.isUnknown()) return WellMeasure.unknown();
        return new WellMeasure(cover.quality(), cover.min().max(BigDecimal.ZERO), cover.max().max(BigDecimal.ZERO), cover.interval());
    }
}
