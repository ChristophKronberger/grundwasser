package at.grundwasser.well;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Private technical well profile with dated construction states.
 */
public record WellProfile(Integer schemaVersion, String wellId, List<WellState> states) {

    public record Elevation(WellMeasure value, String reference) {
        boolean semanticallyEquals(Elevation other) {
            if (other == null) return false;
            return value.semanticallyEquals(other.value)
                    && Objects.equals(reference, other.reference);
        }
    }

    public record Location(BigDecimal lat, BigDecimal lon, String reference) {
        boolean semanticallyEquals(Location other) {
            if (other == null) return false;
            return cmp(lat, other.lat) && cmp(lon, other.lon) && Objects.equals(reference, other.reference);
        }

        private static boolean cmp(BigDecimal a, BigDecimal b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.compareTo(b) == 0;
        }
    }

    public record WellState(
            LocalDate validFrom,
            String reason,
            String constructionType,
            String material,
            String measuringPointId,
            String measuringPointDescription,
            WellMeasure depth,
            WellMeasure pumpTop,
            WellMeasure suctionTop,
            WellMeasure innerDiameter,
            Elevation elevation,
            WellMeasure heightAboveGround,
            Location location
    ) {
        WellState normalized() {
            return new WellState(
                    validFrom,
                    trimOrNull(reason),
                    trimOrNull(constructionType),
                    trimOrNull(material),
                    trimOrNull(measuringPointId),
                    trimOrNull(measuringPointDescription),
                    nonNull(depth).normalized(),
                    nonNull(pumpTop).normalized(),
                    nonNull(suctionTop).normalized(),
                    nonNull(innerDiameter).normalized(),
                    elevation == null ? null : new Elevation(nonNull(elevation.value()).normalized(), trimOrNull(elevation.reference())),
                    nonNull(heightAboveGround).normalized(),
                    location == null ? null : new Location(
                            WellMeasure.normalizeDecimal(location.lat()),
                            WellMeasure.normalizeDecimal(location.lon()),
                            trimOrNull(location.reference()))
            );
        }

        boolean semanticallyEquals(WellState other) {
            if (other == null) return false;
            return Objects.equals(validFrom, other.validFrom)
                    && Objects.equals(reason, other.reason)
                    && Objects.equals(constructionType, other.constructionType)
                    && Objects.equals(material, other.material)
                    && Objects.equals(measuringPointId, other.measuringPointId)
                    && Objects.equals(measuringPointDescription, other.measuringPointDescription)
                    && nonNull(depth).semanticallyEquals(other.depth)
                    && nonNull(pumpTop).semanticallyEquals(other.pumpTop)
                    && nonNull(suctionTop).semanticallyEquals(other.suctionTop)
                    && nonNull(innerDiameter).semanticallyEquals(other.innerDiameter)
                    && eqElevation(elevation, other.elevation)
                    && nonNull(heightAboveGround).semanticallyEquals(other.heightAboveGround)
                    && eqLocation(location, other.location);
        }

        private static WellMeasure nonNull(WellMeasure m) {
            return m == null ? WellMeasure.unknown() : m;
        }

        private static String trimOrNull(String s) {
            if (s == null) return null;
            String t = s.strip();
            return t.isEmpty() ? null : t;
        }

        private static boolean eqElevation(Elevation a, Elevation b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.semanticallyEquals(b);
        }

        private static boolean eqLocation(Location a, Location b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.semanticallyEquals(b);
        }
    }

    WellProfile normalized() {
        List<WellState> sorted = states == null ? List.of() : states.stream()
                .map(WellState::normalized)
                .sorted(Comparator.comparing(WellState::validFrom, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return new WellProfile(schemaVersion, wellId == null ? null : wellId.strip(), sorted);
    }

    boolean semanticallyEquals(WellProfile other) {
        if (other == null) return false;
        WellProfile a = this.normalized();
        WellProfile b = other.normalized();
        if (!Objects.equals(a.schemaVersion, b.schemaVersion)) return false;
        if (!Objects.equals(a.wellId, b.wellId)) return false;
        if (a.states.size() != b.states.size()) return false;
        for (int i = 0; i < a.states.size(); i++) {
            if (!a.states.get(i).semanticallyEquals(b.states.get(i))) return false;
        }
        return true;
    }
}
