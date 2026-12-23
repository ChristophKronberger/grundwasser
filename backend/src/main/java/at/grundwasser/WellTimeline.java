package at.grundwasser;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Resolves the effective construction state for a local calendar date and measuring point.
 */
final class WellTimeline {
    private final WellProfile profile;
    private final List<WellProfile.WellState> ordered;

    WellTimeline(WellProfile validatedProfile) {
        this.profile = WellValidator.validate(validatedProfile).profile();
        this.ordered = this.profile.states().stream()
                .sorted(Comparator.comparing(WellProfile.WellState::validFrom))
                .toList();
    }

    record Selection(WellProfile.WellState state, String reasonCode) {
        boolean isFound() {
            return state != null;
        }
    }

    List<WellProfile.WellState> states() {
        return ordered;
    }

    Selection select(LocalDate measurementDate, String measuringPointId) {
        if (measurementDate == null) return new Selection(null, "MISSING_MEASUREMENT_DATE");
        if (measuringPointId == null || measuringPointId.isBlank()) {
            return new Selection(null, "MISSING_MEASURING_POINT");
        }
        Selection selection = select(measurementDate);
        if (!selection.isFound()) return selection;
        if (!selection.state().measuringPointId().equals(measuringPointId.strip())) {
            return new Selection(null, "MEASURING_POINT_MISMATCH");
        }
        return selection;
    }

    Selection select(LocalDate date) {
        if (date == null) return new Selection(null, "MISSING_MEASUREMENT_DATE");
        WellProfile.WellState chosen = null;
        for (var state : ordered) {
            if (!state.validFrom().isAfter(date)) {
                chosen = state;
            } else {
                break;
            }
        }
        if (chosen == null) {
            return new Selection(null, "BEFORE_FIRST_STATE");
        }
        return new Selection(chosen, null);
    }
}
