package at.grundwasser.well;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Validates, diffs, and conditionally imports private well profile revisions.
 */
final class WellImporter {
    private WellImporter() {}

    enum ChangeKind {
        CREATED,
        UPDATED,
        UNCHANGED
    }

    record AffectedPeriod(LocalDate validFrom, String changeType, String reason) {}

    record Preview(ChangeKind kind, List<AffectedPeriod> periods) {}

    record Result(ChangeKind kind, String versionId, Preview preview) {}

    static Result importProfile(WellStore store, WellProfile rawProfile, Clock clock) {
        return importProfile(store, rawProfile, clock, preview -> {});
    }

    static Result importProfile(
            WellStore store,
            WellProfile rawProfile,
            Clock clock,
            Consumer<Preview> beforeWrite
    ) {
        return importProfile(store, rawProfile, clock, store.readCurrent(), beforeWrite);
    }

    static Result importProfile(
            WellStore store,
            WellProfile rawProfile,
            Clock clock,
            Optional<WellStore.StoredWell> existingOpt,
            Consumer<Preview> beforeWrite
    ) {
        WellProfile next = WellValidator.validate(rawProfile).profile().normalized();

        if (existingOpt.isEmpty()) {
            List<AffectedPeriod> periods = next.states().stream()
                    .map(s -> new AffectedPeriod(s.validFrom(), "ADDED", s.reason()))
                    .toList();
            Preview preview = new Preview(ChangeKind.CREATED, periods);
            beforeWrite.accept(preview);
            var revision = new WellJson.WellRevision(UUID.randomUUID().toString(), clock.instant(), next);
            String versionId = store.writeIfAbsent(revision);
            return new Result(ChangeKind.CREATED, versionId, preview);
        }

        WellStore.StoredWell existing = existingOpt.get();
        WellProfile prev = WellValidator.validate(existing.revision().profile()).profile().normalized();

        if (!prev.wellId().equals(next.wellId())) {
            throw new WellException("WELL_ID_MISMATCH", "brunnenId");
        }

        Map<LocalDate, WellProfile.WellState> prevByDate = byDate(prev);
        Map<LocalDate, WellProfile.WellState> nextByDate = byDate(next);

        for (LocalDate oldDate : prevByDate.keySet()) {
            if (!nextByDate.containsKey(oldDate)) {
                throw new WellException("REMOVED_START_DATE", "gueltigAb");
            }
        }

        if (prev.semanticallyEquals(next)) {
            Preview preview = new Preview(ChangeKind.UNCHANGED, List.of());
            beforeWrite.accept(preview);
            return new Result(ChangeKind.UNCHANGED, existing.versionId(), preview);
        }

        List<AffectedPeriod> affected = new ArrayList<>();
        for (var entry : nextByDate.entrySet()) {
            WellProfile.WellState oldState = prevByDate.get(entry.getKey());
            WellProfile.WellState newState = entry.getValue();
            if (oldState == null) {
                affected.add(new AffectedPeriod(entry.getKey(), "ADDED", newState.reason()));
            } else if (!oldState.semanticallyEquals(newState)) {
                affected.add(new AffectedPeriod(entry.getKey(), "MODIFIED", newState.reason()));
            }
        }

        Preview preview = new Preview(ChangeKind.UPDATED, List.copyOf(affected));
        beforeWrite.accept(preview);
        var revision = new WellJson.WellRevision(UUID.randomUUID().toString(), clock.instant(), next);
        String versionId = store.writeIfMatch(revision, existing.eTag());
        return new Result(ChangeKind.UPDATED, versionId, preview);
    }

    private static Map<LocalDate, WellProfile.WellState> byDate(WellProfile profile) {
        Map<LocalDate, WellProfile.WellState> map = new LinkedHashMap<>();
        for (var s : profile.states()) {
            map.put(s.validFrom(), s);
        }
        return map;
    }
}
