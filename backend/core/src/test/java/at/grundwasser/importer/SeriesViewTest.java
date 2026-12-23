package at.grundwasser.importer;

import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeriesViewTest {
    private static final LocalDate TODAY = LocalDate.of(2028,2,29);

    private Observation sample(String date, int value) {
        var key = new Observation.Key("000001", Observation.Series.OOE, LocalDateTime.parse(date));
        return new Observation(key, BigDecimal.valueOf(value), "140", Instant.EPOCH);
    }

    @Test void leapDayAndCompleteDay() {
        var rows = new ArrayList<Observation>();
        for (int h = 0; h < 24; h++) {
            rows.add(sample("2026-02-27T%02d:00".formatted(h), h < 12 ? 100 : 102));
        }
        rows.add(sample("2026-02-28T00:00", 103));
        var points = SeriesView.build(rows, TODAY);
        assertEquals(2, points.size());
        assertEquals("COMPLETE", points.getFirst().quality());
        assertEquals("101", points.getFirst().value().toPlainString());
        assertEquals("HOUR", points.getLast().resolution());
    }

    @Test void equalHoursAndSingleMeasurement() {
        var points = SeriesView.build(List.of(sample("2025-07-01T22:00",100),
                sample("2025-07-01T22:30",102), sample("2025-07-01T23:59",103),
                sample("2025-07-02T00:00",105), sample("2025-07-04T00:00",106)), TODAY);
        assertEquals("102", points.getFirst().value().toPlainString());
        assertEquals(3, points.getFirst().measurements());
        assertEquals(2, points.getFirst().hours());
        assertEquals("105", points.get(1).value().toPlainString());
        assertEquals("PARTIAL", points.get(1).quality());
        assertNull(points.get(2).value());
        assertEquals("GAP", points.get(2).quality());
    }

    @Test void summerBoundaryAndCurrentMean() {
        var first = sample("2027-07-01T23:59", 102);
        var next = sample("2027-07-02T00:00", 103);
        assertEquals(Instant.parse("2027-07-01T22:59:00Z"), first.key().utc());
        assertEquals(Instant.parse("2027-07-01T23:00:00Z"), next.key().utc());
        var points = SeriesView.build(List.of(sample("2027-07-01T23:29",100), first, next), TODAY);
        assertEquals("101", points.getFirst().value().toPlainString());
        assertEquals(2, points.size());
    }
}
