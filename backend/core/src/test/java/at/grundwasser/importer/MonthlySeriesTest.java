package at.grundwasser.importer;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MonthlySeriesTest {
    static final String CSV = """
            HZB-Nummer: ;000001
            Exportzeitreihe: ;GWS,I,Mit,M,1,A,Z,0,,,
            Einheit: ;m ü.A.
            Werte:
            01.01.2032 00:00:00 ;0,00;ok
            01.02.2032 00:00:00 ;Lücke;
            01.03.2032 00:00:00 ;101,25;
            01.04.2032 00:00:00 ;Lücke;
            """;
    @Test void calendar() {
        var rows = MonthlySeries.parse(CSV.getBytes(), SourcesTest.SELECTED, Instant.EPOCH);
        assertEquals(3, rows.size());
        assertEquals("0.00", rows.getFirst().value().toPlainString());
        assertEquals("ok", rows.getFirst().status());
        assertNull(rows.get(1).value());
        assertEquals("101.25", rows.getLast().value().toPlainString());
        assertEquals(2, MonthlySeries.parse(CSV.replace("01.02.2032 00:00:00 ;Lücke;","").getBytes(),
                SourcesTest.SELECTED, Instant.EPOCH).size());
    }

    @Test void rejectWholeFile() {
        for (var invalid : new String[]{CSV.replace("000001","000002"), CSV.replace("m ü.A.","cm"),
                CSV.replace("I,Mit,M","M,Min,J"), CSV.substring(0, CSV.indexOf("01.01")),
                CSV.replace("01.04","01.03"), CSV.replace("01.04","02.04"), CSV+"invalid"})
            assertThrows(IllegalArgumentException.class, () ->
                MonthlySeries.parse(invalid.getBytes(), SourcesTest.SELECTED, Instant.EPOCH));
    }
}
