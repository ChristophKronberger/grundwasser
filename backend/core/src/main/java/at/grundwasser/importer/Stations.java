package at.grundwasser.importer;

import java.util.Arrays;
import java.util.Set;
import java.util.HashSet;

public final class Stations {
    private final Set<String> ids;

    public Stations(String configuration) {
        if (configuration == null || !configuration.matches("[0-9]{6}(,[0-9]{6})*")) {
            throw new IllegalArgumentException("INVALID_STATION_CONFIGURATION");
        }
        ids = new HashSet<>(Arrays.asList(configuration.split(",")));
    }

    public java.util.List<String> selectedIds() {
        return ids.stream().sorted().toList();
    }

    boolean includes(String id) {
        return ids.contains(id);
    }

    void require(String id) {
        if (!includes(id)) {
            throw new IllegalArgumentException("STATION_MISMATCH");
        }
    }
}
