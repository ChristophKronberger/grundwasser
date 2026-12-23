package at.grundwasser.importer;

import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static at.grundwasser.importer.Observation.*;
import static java.util.stream.Collectors.*;

public final class SeriesView {
    public record Point(String station, String resolution, LocalDateTime start, BigDecimal value,
                 int measurements, int hours, String quality) {}

    private static BigDecimal mean(List<BigDecimal> values) {
        if (values.isEmpty()) return null;
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), MathContext.DECIMAL128);
    }

    public static List<Point> build(Collection<Observation> rows, LocalDate today) {
        var result = new ArrayList<Point>();
        var stations = rows.stream().collect(groupingBy(row -> row.key().station(), TreeMap::new, toList()));
        for (var entry : stations.entrySet()) {
            String id = entry.getKey();
            var hours = new TreeMap<LocalDateTime, List<BigDecimal>>();
            for (var row : entry.getValue()) {
                var key = row.key();
                if (key.series() != Series.OOE) {
                    result.add(new Point(id, key.series().name(), key.time(), row.value(),
                            row.value() == null ? 0 : 1, 0, row.value() == null ? "GAP" : "SOURCE"));
                    continue;
                }
                var bucket = hours.computeIfAbsent(key.time().truncatedTo(ChronoUnit.HOURS), k -> new ArrayList<>());
                if (row.value() != null) bucket.add(row.value());
            }
            if (hours.isEmpty()) continue;
            var cutoff = today.minusYears(2);
            for (var day = hours.firstKey().toLocalDate(); !day.isAfter(hours.lastKey().toLocalDate()); day = day.plusDays(1)) {
                var means = new ArrayList<BigDecimal>();
                int count = 0;
                for (int h = 0; h < 24; h++) {
                    var time = day.atTime(h, 0);
                    var samples = hours.getOrDefault(time, List.of());
                    BigDecimal value = mean(samples);
                    if (value != null) means.add(value);
                    count += samples.size();
                    if (!day.isBefore(cutoff) && !time.isBefore(hours.firstKey()) && !time.isAfter(hours.lastKey())) {
                        result.add(new Point(id, "HOUR", time, value, samples.size(),
                                value == null ? 0 : 1, value == null ? "GAP" : "OBSERVED"));
                    }
                }
                if (day.isBefore(cutoff)) {
                    String quality = means.isEmpty() ? "GAP" : means.size() == 24 ? "COMPLETE" : "PARTIAL";
                    result.add(new Point(id, "DAY", day.atStartOfDay(), mean(means), count, means.size(), quality));
                }
            }
        }
        return result;
    }
}
