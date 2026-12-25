package at.grundwasser.importer;

import java.time.*;
import java.util.*;

public final class MonthlySeries {
    private MonthlySeries() {}

    public static List<Observation> parse(byte[] bytes, Stations stations, Instant retrieved) {
        var rows = new ArrayList<>(Sources.parse("ehyd", bytes, stations, retrieved));
        LocalDateTime previous = null;
        for (var row : rows) {
            var time = row.key().time();
            if (row.key().series() != Observation.Series.MONTH)
                throw new IllegalArgumentException("NOT_MONTHLY");
            if (time.getDayOfMonth() != 1 || !time.toLocalTime().equals(LocalTime.MIDNIGHT)
                    || previous != null && !time.isAfter(previous))
                throw new IllegalArgumentException("INVALID_MONTH");
            previous = time;
        }
        // The trailing gap marks the exclusive end of the export.
        if (rows.getLast().value() == null) rows.removeLast();
        if (rows.isEmpty()) throw new IllegalArgumentException("EMPTY_SERIES");
        return List.copyOf(rows);
    }
}
