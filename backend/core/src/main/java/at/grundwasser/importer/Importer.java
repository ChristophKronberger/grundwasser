package at.grundwasser.importer;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class Importer {
    public static void main(String[] args) {
        int status = run(args, System.getenv(), Sources::download);
        if (status != 0) System.exit(status);
    }

    interface Download {
        byte[] fetch() throws Exception;
    }

    static int run(String[] args, Map<String, String> env, Download download) {
        try {
            var stations = new Stations(env.get("STATION_IDS"));
            Path root = Path.of(env.get("GROUNDWATER_HOME")).toRealPath();
            for (Path parent = root; parent != null; parent = parent.getParent()) {
                if (Files.exists(parent.resolve(".git"))) throw new IOException();
            }
            if (Files.isSymbolicLink(root.resolve("raw"))) throw new IOException();
            if ("status".equals(args[0])) {
                try (var lines = Files.lines(root.resolve("series.csv"))) {
                    Instant latest = lines.skip(1).map(line -> line.split(";"))
                            .filter(fields -> fields[1].equals("HOUR") || fields[1].equals("DAY"))
                            .map(fields -> Instant.parse(fields[8])).max(Instant::compareTo).orElseThrow();
                    System.out.println("OOE_AGE_SECONDS=" + Duration.between(latest, Instant.now()).toSeconds());
                }
                return 0;
            }
            var archive = new Archive(root.resolve("raw"), stations);
            switch (args[0]) {
                case "fetch" -> {
                    byte[] data = download.fetch();
                    archive.ingest("ooe", Instant.now(), data);
                }
                case "ooe", "ehyd" -> archive.ingest(args[0], Instant.parse(args[2]), Files.readAllBytes(Path.of(args[1])));
                case "rebuild" -> { }
                default -> throw new IllegalArgumentException();
            }
            publish(root, archive, LocalDate.now(ZoneOffset.ofHours(1)));
            return 0;
        } catch (Exception e) {
            String message = switch (String.valueOf(e.getMessage())) {
                case "INVALID_STATION_CONFIGURATION" -> "INVALID_STATION_CONFIGURATION";
                case "STATION_MISMATCH" -> "STATION_MISMATCH";
                default -> "IMPORT_FAILED";
            };
            System.err.println(message);
            return 1;
        }
    }

    static void publish(Path root, Archive archive, LocalDate today) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(root.resolve(".lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            var rows = archive.rebuild().values();
            if (rows.isEmpty()) throw new IOException();
            var points = SeriesView.build(rows, today);
            var contents = new StringBuilder("station;resolution;source_time;value;measurements;hours;quality;unit;last_retrieval\n");
            var retrieved = rows.stream().collect(Collectors.toMap(
                    row -> List.of(row.key().station(), row.key().series()), Observation::retrieved,
                    (a, b) -> a.isAfter(b) ? a : b));
            for (var point : points) {
                boolean ooe = point.resolution().equals("DAY") || point.resolution().equals("HOUR");
                var series = ooe ? Observation.Series.OOE : Observation.Series.valueOf(point.resolution());
                contents.append(String.join(";", point.station(), point.resolution(), point.start().toString(),
                        point.value() == null ? "" : point.value().toPlainString(), String.valueOf(point.measurements()),
                        String.valueOf(point.hours()), point.quality(), ooe ? "m" : "m ü.A.",
                        retrieved.get(List.of(point.station(), series)).toString())).append('\n');
            }
            Path temp = Files.createTempFile(root, ".series", ".tmp");
            try {
                Files.writeString(temp, contents);
                Files.move(temp, root.resolve("series.csv"), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }
}
