package at.grundwasser.measurements;

import at.grundwasser.well.WellCalculator;
import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellTimeline;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Derived values for one local day. Keep the original reading even without a usable profile. */
public record MeasurementView(LocalDate date, BigDecimal depthM, String measuringPointId,
                       WellMeasure suctionTopM, WellMeasure waterCm, WellMeasure pumpCoverCm,
                       WellMeasure usableCm, WellMeasure suctionCoverCm, String reasonCode) {
    static MeasurementView calculate(WellTimeline timeline, LocalDate date, BigDecimal depthM) {
        if (timeline == null) return unavailable(date, depthM, "MISSING_PROFILE");
        var selection = timeline.select(date);
        if (!selection.isFound()) return unavailable(date, depthM, selection.reasonCode());

        var state = selection.state();
        var result = WellCalculator.calculate(state, depthM);
        var usable = UsableWater.fromSuctionCoverCm(result.suctionCoverCm());
        String reason = result.contradictionCode();
        if (reason == null && usable.isUnknown()) reason = "MISSING_SUCTION";
        return new MeasurementView(date, depthM, state.measuringPointId(), state.suctionTop(),
                result.waterColumnCm(), result.pumpCoverCm(), usable, result.suctionCoverCm(), reason);
    }

    private static MeasurementView unavailable(LocalDate date, BigDecimal depthM, String reason) {
        var unknown = WellMeasure.unknown();
        return new MeasurementView(date, depthM, null, unknown, unknown, unknown, unknown, unknown, reason);
    }

    /** Caller passes the immediately preceding day with a reading, including incomplete readings. */
    WellMeasure changeCm(MeasurementView previous) {
        if (previous == null || !previous.date.isBefore(date)
                || usableCm.isUnknown() || previous.usableCm.isUnknown()
                || usableCm.interval() || previous.usableCm.interval()
                || !Objects.equals(measuringPointId, previous.measuringPointId)
                || suctionTopM.min().compareTo(previous.suctionTopM.min()) != 0) {
            return WellMeasure.unknown();
        }
        var delta = usableCm.min().subtract(previous.usableCm.min());
        return usableCm.isEstimated() || previous.usableCm.isEstimated()
                ? WellMeasure.estimated(delta) : WellMeasure.measured(delta);
    }
}
