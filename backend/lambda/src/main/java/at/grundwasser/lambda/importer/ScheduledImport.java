package at.grundwasser.lambda.importer;

import at.grundwasser.importer.Archive;
import at.grundwasser.importer.Observation;
import at.grundwasser.importer.SeriesView;
import at.grundwasser.importer.Sources;
import at.grundwasser.importer.Stations;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.ssm.SsmClient;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.*;

@jakarta.inject.Named("scheduled-import")
public final class ScheduledImport implements RequestStreamHandler {
    private static final ZoneOffset MEZ = ZoneOffset.ofHours(1);
    private final String table = System.getenv("SERIES_TABLE");

    @Override public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        var credentials = EnvironmentVariableCredentialsProvider.create();
        try (var http = UrlConnectionHttpClient.create();
             var ssm = SsmClient.builder().httpClient(http).credentialsProvider(credentials).build();
             var s3 = S3Client.builder().httpClient(http).credentialsProvider(credentials).build();
             var db = DynamoDbClient.builder().httpClient(http).credentialsProvider(credentials).build()) {
            String config = ssm.getParameter(p -> p.name(System.getenv("STATION_PARAMETER"))
                    .withDecryption(true)).parameter().value();
            var stations = new Stations(config);
            byte[] raw = Sources.download();
            Instant now = Instant.now();
            var rows = Sources.parse("ooe", raw, stations, now);
            upload(s3, stations, raw, now);
            var today = now.atOffset(MEZ).toLocalDate();
            for (var point : SeriesView.build(rows, today)) {
                boolean inferredGap = point.hours() == 0 && rows.stream().noneMatch(r ->
                        r.key().station().equals(point.station())
                                && r.key().time().truncatedTo(java.time.temporal.ChronoUnit.HOURS).equals(point.start()));
                if (inferredGap) {
                    // A missing timestamp in this export must not erase a previously observed value.
                    try {
                        db.putItem(p -> p.tableName(table).item(item(point, now))
                                .conditionExpression("attribute_not_exists(#s)")
                                .expressionAttributeNames(Map.of("#s", "series")));
                    } catch (ConditionalCheckFailedException ignored) {
                        // Existing observation takes precedence over an inferred gap.
                    }
                } else {
                    db.putItem(p -> p.tableName(table).item(item(point, now)));
                }
            }
            for (String id : rows.stream().map(r -> r.key().station()).distinct().toList()) {
                compact(db, id, today, now);
            }
            db.putItem(p -> p.tableName(table).item(Map.of(
                    "series", fromS("IMPORT_STATUS"),
                    "time", fromS("LATEST"),
                    "updated", fromS(now.toString()))));
        } catch (Exception e) {
            throw new IOException("IMPORT_FAILED");
        }
    }

    private void upload(S3Client s3, Stations stations, byte[] raw, Instant now) throws IOException {
        Path directory = Files.createTempDirectory("import");
        try {
            new Archive(directory, stations).ingest("ooe", now, raw);
            try (var files = Files.list(directory)) {
                Path file = files.findFirst().orElseThrow();
                try {
                    s3.putObject(p -> p.bucket(System.getenv("ARCHIVE_BUCKET")).key("raw/" + file.getFileName()),
                            RequestBody.fromFile(file));
                } finally {
                    Files.deleteIfExists(file);
                }
            }
        } finally {
            Files.deleteIfExists(directory);
        }
    }

    private static Map<String, AttributeValue> key(String station, String resolution, LocalDateTime time) {
        return Map.of("series", fromS(station + "#" + resolution), "time", fromS(time.toString()));
    }

    private static Map<String, AttributeValue> item(SeriesView.Point point, Instant now) {
        var item = new HashMap<>(key(point.station(), point.resolution(), point.start()));
        if (point.value() != null) item.put("value", fromN(point.value().toPlainString()));
        item.put("quality", fromS(point.quality()));
        item.put("hours", fromN(Integer.toString(point.hours())));
        item.put("measurements", fromN(Integer.toString(point.measurements())));
        item.put("updated", fromS(now.toString()));
        return item;
    }

    // One transaction replaces at most 24 hourly rows. A retry sees either the whole day or none of it.
    private void compact(DynamoDbClient db, String id, LocalDate today, Instant now) {
        var query = QueryRequest.builder().tableName(table).consistentRead(true)
                .keyConditionExpression("#s = :series AND #t < :cut")
                .expressionAttributeNames(Map.of("#s", "series", "#t", "time"))
                .expressionAttributeValues(Map.of(":series", fromS(id + "#HOUR"),
                        ":cut", fromS(today.minusYears(2).toString()))).build();
        var days = db.queryPaginator(query).items().stream().collect(Collectors.groupingBy(
                row -> LocalDateTime.parse(row.get("time").s()).toLocalDate()));
        for (var day : days.values()) {
            var writes = new ArrayList<TransactWriteItem>();
            var observations = new ArrayList<Observation>();
            int count = 0;
            for (var row : day) {
                var time = LocalDateTime.parse(row.get("time").s());
                var value = row.get("value");
                count += Integer.parseInt(row.get("measurements").n());
                observations.add(new Observation(new Observation.Key(id, Observation.Series.OOE, time),
                        value == null ? null : new java.math.BigDecimal(value.n()), "", now));
                writes.add(TransactWriteItem.builder().delete(d -> d.tableName(table).key(key(id,"HOUR",time))).build());
            }
            var daily = item(SeriesView.build(observations, today).getFirst(), now);
            daily.put("measurements", fromN(Integer.toString(count)));
            writes.add(TransactWriteItem.builder().put(p -> p.tableName(table).item(daily)).build());
            db.transactWriteItems(t -> t.transactItems(writes));
        }
    }
}
