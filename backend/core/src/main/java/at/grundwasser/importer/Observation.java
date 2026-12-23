package at.grundwasser.importer;

import java.math.BigDecimal;
import java.time.*;

public record Observation(Key key, BigDecimal value, String status, Instant retrieved) {
    public enum Series { OOE, MONTH, MINIMUM, MAXIMUM }

    // Only OÖ timestamps are instants. eHYD dates retain their source calendar.
    public record Key(String station, Series series, LocalDateTime time) {
        Instant utc() {
            if (series != Series.OOE) throw new IllegalStateException("NO_SOURCE_OFFSET");
            return time.toInstant(ZoneOffset.ofHours(1));
        }
    }

    String unit() {
        return key.series == Series.OOE ? "m" : "m ü.A.";
    }
}
