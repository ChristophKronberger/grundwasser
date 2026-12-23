package at.grundwasser.importer;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;
import static java.nio.file.StandardCopyOption.*;

public final class Archive {
    private final Path directory;
    private final Stations stations;

    public Archive(Path directory, Stations stations) throws IOException {
        this.directory = Files.createDirectories(directory);
        this.stations = stations;
    }

    private static String digest(byte[] raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public void ingest(String source, Instant retrieved, byte[] raw) throws IOException {
        Sources.parse(source, raw, stations, retrieved);
        String name = retrieved.getEpochSecond() + "_" + retrieved.getNano() + "_" + source + "_" + digest(raw) + ".gz";
        Path temp = Files.createTempFile(directory, ".incoming", ".tmp");
        try {
            try (var out = new GZIPOutputStream(Files.newOutputStream(temp))) {
                out.write(raw);
            }
            Files.move(temp, directory.resolve(name), ATOMIC_MOVE, REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    static byte[] read(Path file) throws IOException {
        try (var in = new GZIPInputStream(Files.newInputStream(file))) {
            byte[] raw = in.readAllBytes();
            if (!file.getFileName().toString().endsWith("_" + digest(raw) + ".gz")) {
                throw new IOException("CHECKSUM_FAILED");
            }
            return raw;
        }
    }

    Map<Observation.Key, Observation> rebuild() throws IOException {
        var current = new LinkedHashMap<Observation.Key, Observation>();
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".gz")).sorted().toList()) {
                String[] parts = file.getFileName().toString().split("_");
                Instant retrieved = Instant.ofEpochSecond(Long.parseLong(parts[0]), Long.parseLong(parts[1]));
                for (var row : Sources.parse(parts[2], read(file), stations, retrieved)) {
                    current.merge(row.key(), row, (old, next) -> old.retrieved().isAfter(next.retrieved()) ? old : next);
                }
            }
        }
        return current;
    }
}
