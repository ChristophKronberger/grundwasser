package at.grundwasser.importer;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StationsTest {
    @Test void privateSelection() {
        var stations = new Stations("000001,000003");
        assertTrue(stations.includes("000001"));
        assertFalse(stations.includes("000002"));
        assertTrue(stations.includes("000003"));
        assertEquals("STATION_MISMATCH", assertThrows(IllegalArgumentException.class,
                () -> stations.require("000002")).getMessage());
    }

    @Test void invalidConfigurationIsRedacted() {
        for (String value : new String[]{null, "", " ", "000001,", "private-name"}) {
            assertEquals("INVALID_STATION_CONFIGURATION", assertThrows(IllegalArgumentException.class,
                    () -> new Stations(value)).getMessage());
        }
    }
}
