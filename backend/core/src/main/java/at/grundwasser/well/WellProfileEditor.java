package at.grundwasser.well;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Operations for the private profile form. */
public final class WellProfileEditor {
    private static final ZoneId VIENNA = ZoneId.of("Europe/Vienna");

    private WellProfileEditor() {}

    /** A null expected tag means creation. Use one snapshot for both editing and the conditional write. */
    public static void save(WellStore store, WellJson.EditRequest request, String expectedTag, Clock clock) {
        Optional<WellStore.StoredWell> snapshot;
        try {
            snapshot = store.readCurrent();
            if (expectedTag == null ? snapshot.isPresent()
                    : snapshot.isEmpty() || !expectedTag.equals(snapshot.get().eTag())) {
                throw new WellException("CONFLICT");
            }
            snapshot.ifPresent(current -> WellValidator.validate(current.revision().profile()));
        } catch (WellException e) {
            throw storageFailure(e);
        }

        WellProfile next = change(snapshot, request);
        try {
            WellImporter.importProfile(store, next, clock, snapshot, preview -> {});
        } catch (WellException e) {
            throw storageFailure(e);
        }
    }

    private static WellException storageFailure(WellException e) {
        return "CONFLICT".equals(e.code()) ? e : new WellException("PROFILE_UNAVAILABLE");
    }

    static WellProfile change(Optional<WellStore.StoredWell> existing, WellJson.EditRequest request) {
        var phase = request.phase();
        if (phase.validFrom() == null) throw new WellException("MISSING_FIELD", "gueltigAb");
        if (request.action() == null) throw new WellException("MISSING_FIELD", "action");

        if ("create".equals(request.action())) {
            if (existing.isPresent()) throw new WellException("CONFLICT");
            String id = System.getenv("MANUAL_WELL_ID");
            if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
            return WellValidator.validate(new WellProfile(1, id,
                    List.of(withReference(phase, UUID.randomUUID().toString(), null)))).profile();
        }

        var profile = existing.orElseThrow(() -> new WellException("CONFLICT")).revision().profile();
        var timeline = new WellTimeline(profile);
        var states = new ArrayList<>(timeline.states());
        var exact = states.stream().filter(s -> s.validFrom().equals(phase.validFrom())).findFirst();
        switch (request.action()) {
            case "add" -> {
                if (exact.isPresent()) throw new WellException("DUPLICATE_DATE", "gueltigAb");
                var reference = timeline.select(phase.validFrom()).state();
                if (reference == null) reference = states.getFirst();
                states.add(withReference(phase, reference.measuringPointId(), reference));
            }
            case "correct" -> {
                var reference = exact.orElseThrow(() -> new WellException("UNKNOWN_DATE", "gueltigAb"));
                states.set(states.indexOf(reference), withReference(phase, reference.measuringPointId(), reference));
            }
            default -> throw new WellException("INVALID_ACTION", "action");
        }
        return WellValidator.validate(new WellProfile(profile.schemaVersion(), profile.wellId(), states)).profile();
    }

    private static WellProfile.WellState withReference(WellProfile.WellState phase, String measuringPointId,
                                                       WellProfile.WellState reference) {
        return new WellProfile.WellState(phase.validFrom(), phase.reason(), phase.constructionType(),
                phase.material(), measuringPointId, phase.measuringPointDescription(),
                phase.depth(), phase.pumpTop(), phase.suctionTop(), phase.innerDiameter(),
                reference == null ? null : reference.elevation(),
                reference == null ? WellMeasure.unknown() : reference.heightAboveGround(),
                reference == null ? null : reference.location());
    }

    static LocalDate currentDate(WellProfile profile, Clock clock) {
        var selection = new WellTimeline(profile).select(LocalDate.now(clock.withZone(VIENNA)));
        return selection.isFound() ? selection.state().validFrom() : null;
    }
}
