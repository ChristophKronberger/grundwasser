package at.grundwasser.lambda.history;

import at.grundwasser.importer.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;

final class HistoryImport {
    static final ObjectMapper JSON = new ObjectMapper();
    record Input(String key, String version) {}
    record FileData(byte[] bytes, String retrieved) {}
    interface Store {
        FileData read(Input input);
        boolean finished(String report);
        void put(String key, byte[] bytes);
        String write(Observation row, String hash, String manifest);
    }

    private final String bucket;
    private final Stations stations;
    private final Store store;

    static Stations selection(software.amazon.awssdk.services.ssm.SsmClient ssm) {
        return new Stations(ssm.getParameter(p -> p.name(System.getenv("STATION_PARAMETER"))
                .withDecryption(true)).parameter().value());
    }

    HistoryImport(String bucket, Stations stations, Store store) {
        this.bucket = bucket;
        this.stations = stations;
        this.store = store;
    }

    static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException();
        }
    }

    void process(JsonNode event) {
        boolean failed = false;
        for (var record : event.path("Records")) {
            try {
                var s3 = record.path("s3");
                if (!record.path("eventName").asText().startsWith("ObjectCreated:")
                        || !bucket.equals(s3.path("bucket").path("name").asText())) continue;
                var object = s3.path("object");
                String key = URLDecoder.decode(object.path("key").asText(), StandardCharsets.UTF_8);
                if (!key.startsWith("incoming/") || !key.endsWith(".csv")) continue;
                String version = object.path("versionId").asText("");
                if (version.isBlank() || version.equals("null")) throw new IllegalStateException();
                ingest(new Input(key, version));
            } catch (Exception ignored) {
                failed = true;
            }
        }
        if (failed) throw new IllegalStateException("HISTORY_IMPORT_FAILED");
    }

    private void ingest(Input input) throws Exception {
        String id = digest(String.join("\0", bucket, input.key(), input.version()).getBytes(StandardCharsets.UTF_8));
        String report = "reports/" + id + ".json";
        if (store.finished(report)) return;
        var file = store.read(input);
        String hash = digest(file.bytes());
        var meta = JSON.createObjectNode().put("source","eHYD").put("bucket",bucket)
                .put("key",input.key()).put("version",input.version()).put("sha256",hash)
                .put("processed",Instant.now().toString());
        List<Observation> rows;
        try {
            if (file.retrieved() == null) throw new DateTimeException("missing");
            var instant = OffsetDateTime.parse(file.retrieved()).toInstant();
            meta.put("retrieved",instant.toString());
            rows = MonthlySeries.parse(file.bytes(), stations, instant);
        } catch (DateTimeException | IllegalArgumentException e) {
            String reason = e instanceof DateTimeException ? "INVALID_RETRIEVED_AT" : e.getMessage();
            store.put(report, JSON.writeValueAsBytes(meta.put("status","REJECTED").put("reason",reason)));
            return;
        }
        String archive = "archive/ehyd/" + hash;
        String manifest = "archive/manifests/" + id + ".json";
        store.put(archive, file.bytes());
        meta.put("archive",archive).put("station",rows.getFirst().key().station());
        store.put(manifest, JSON.writeValueAsBytes(meta));
        var gaps = meta.putArray("gaps");
        var counts = meta.putObject("counts");
        var months = meta.putArray("months");
        for (var row : rows) {
            String month = YearMonth.from(row.key().time()).toString();
            months.add(month);
            if (row.value() == null) gaps.add(month);
            String outcome = store.write(row, hash, manifest);
            counts.put(outcome, counts.path(outcome).asInt()+1);
        }
        meta.put("manifest",manifest).put("status",counts.has("CONFLICT") ? "CONFLICT" : "SUCCESS");
        store.put(report, JSON.writeValueAsBytes(meta));
    }
}
