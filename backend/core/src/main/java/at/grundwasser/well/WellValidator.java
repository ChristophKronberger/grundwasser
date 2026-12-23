package at.grundwasser.well;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validates private well profiles using neutral error codes and field names only.
 */
final class WellValidator {
    private static final int SUPPORTED_SCHEMA = 1;
    private static final BigDecimal LAT_MIN = new BigDecimal("-90");
    private static final BigDecimal LAT_MAX = new BigDecimal("90");
    private static final BigDecimal LON_MIN = new BigDecimal("-180");
    private static final BigDecimal LON_MAX = new BigDecimal("180");

    private WellValidator() {}

    record Result(WellProfile profile, List<String> warnings) {}

    static Result validate(WellProfile profile) {
        if (profile == null) throw new WellException("MISSING_PROFILE");
        if (profile.schemaVersion() == null) throw new WellException("MISSING_FIELD", "schemaVersion");
        if (profile.schemaVersion() != SUPPORTED_SCHEMA) throw new WellException("UNSUPPORTED_SCHEMA", "schemaVersion");
        if (isBlank(profile.wellId())) throw new WellException("MISSING_FIELD", "brunnenId");
        if (profile.states() == null || profile.states().isEmpty()) {
            throw new WellException("MISSING_FIELD", "zustaende");
        }

        Set<LocalDate> seenDates = new HashSet<>();
        List<String> warnings = new ArrayList<>();
        for (var state : profile.states()) {
            if (state == null) throw new WellException("MISSING_FIELD", "zustaende");
            validateState(state, seenDates, warnings);
        }
        return new Result(profile.normalized(), List.copyOf(warnings));
    }

    private static void validateState(WellProfile.WellState s, Set<LocalDate> seenDates, List<String> warnings) {
        if (s.validFrom() == null) throw new WellException("MISSING_FIELD", "gueltigAb");
        if (!seenDates.add(s.validFrom())) throw new WellException("DUPLICATE_DATE", "gueltigAb");
        if (isBlank(s.reason())) throw new WellException("MISSING_FIELD", "grund");
        if (isBlank(s.constructionType())) throw new WellException("MISSING_FIELD", "bauart");
        if (isBlank(s.measuringPointId())) throw new WellException("MISSING_FIELD", "messpunktId");
        if (isBlank(s.measuringPointDescription())) throw new WellException("MISSING_FIELD", "messpunktBeschreibung");

        if (s.depth() == null || s.depth().isUnknown()) {
            throw new WellException("MISSING_FIELD", "tiefe");
        }
        validateMeasure(s.depth(), "tiefe", true);
        validateMeasure(s.pumpTop(), "pumpenoberkante", false);
        validateMeasure(s.suctionTop(), "ansaugkante", false);
        validateMeasure(s.innerDiameter(), "innendurchmesser", true);
        validateMeasure(s.heightAboveGround(), "hoeheUeberGelaende", false);

        if (s.elevation() != null) {
            if (s.elevation().value() == null || s.elevation().value().isUnknown()) {
                throw new WellException("MISSING_FIELD", "seehoehe");
            }
            validateMeasure(s.elevation().value(), "seehoehe", false);
            if (isBlank(s.elevation().reference())) {
                throw new WellException("MISSING_FIELD", "seehoehe.bezug");
            }
        }
        if (s.location() != null) {
            var loc = s.location();
            if (loc.lat() == null) throw new WellException("MISSING_FIELD", "standort.lat");
            if (loc.lon() == null) throw new WellException("MISSING_FIELD", "standort.lon");
            if (loc.lat().compareTo(LAT_MIN) < 0 || loc.lat().compareTo(LAT_MAX) > 0) {
                throw new WellException("INVALID_RANGE", "standort.lat");
            }
            if (loc.lon().compareTo(LON_MIN) < 0 || loc.lon().compareTo(LON_MAX) > 0) {
                throw new WellException("INVALID_RANGE", "standort.lon");
            }
            if (isBlank(loc.reference())) throw new WellException("MISSING_FIELD", "standort.bezug");
        }

        validateOrder(s.pumpTop(), s.suctionTop(), s.depth(), warnings);
    }

    private static void validateMeasure(WellMeasure m, String field, boolean mustBePositive) {
        if (m == null || m.isUnknown()) return;
        if (m.quality() == null) throw new WellException("MISSING_FIELD", field + ".qualitaet");
        if (m.interval()) {
            if (m.quality() != WellMeasure.Quality.ESTIMATED) {
                throw new WellException("INVALID_QUALITY", field);
            }
            if (m.min() == null || m.max() == null) {
                throw new WellException("INCOMPLETE_RANGE", field);
            }
            if (m.min().compareTo(m.max()) > 0) {
                throw new WellException("INVALID_RANGE", field);
            }
        } else {
            if (m.min() == null || m.max() == null) {
                throw new WellException("MISSING_FIELD", field + ".wert");
            }
            if (m.min().compareTo(m.max()) != 0) {
                throw new WellException("INVALID_RANGE", field);
            }
        }
        if (mustBePositive && (m.min().compareTo(BigDecimal.ZERO) <= 0 || m.max().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new WellException("INVALID_POSITIVE", field);
        }
    }

    private static void validateOrder(WellMeasure pumpTop, WellMeasure suctionTop, WellMeasure depth, List<String> warnings) {
        boolean hasPump = pumpTop != null && pumpTop.isKnown();
        boolean hasSuction = suctionTop != null && suctionTop.isKnown();
        if (!hasPump && !hasSuction) return;

        if (hasPump && pumpTop.min().compareTo(depth.max()) > 0) {
            throw new WellException("INVALID_ORDER", "pumpenoberkante");
        }
        if (hasSuction && suctionTop.min().compareTo(depth.max()) > 0) {
            throw new WellException("INVALID_ORDER", "ansaugkante");
        }
        if (hasPump && hasSuction && pumpTop.min().compareTo(suctionTop.max()) > 0) {
            throw new WellException("INVALID_ORDER", "pumpenoberkante");
        }

        if (hasPump && hasSuction && pumpTop.max().compareTo(suctionTop.min()) > 0) {
            warnings.add("PARTIAL_ORDER_OVERLAP:pumpenoberkante");
        }
        if (hasSuction && suctionTop.max().compareTo(depth.min()) > 0) {
            warnings.add("PARTIAL_ORDER_OVERLAP:ansaugkante");
        } else if (hasPump && !hasSuction && pumpTop.max().compareTo(depth.min()) > 0) {
            warnings.add("PARTIAL_ORDER_OVERLAP:pumpenoberkante");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
