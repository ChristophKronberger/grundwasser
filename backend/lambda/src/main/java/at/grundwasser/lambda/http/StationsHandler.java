package at.grundwasser.lambda.http;

import at.grundwasser.importer.Stations;
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Named;
import java.io.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.*;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.ssm.SsmClient;
import static at.grundwasser.lambda.http.GatewayHttp.*;

@Named("stations")
public final class StationsHandler implements RequestStreamHandler {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String owner;
    private final Supplier<String> selection;
    private final Function<QueryRequest, QueryResponse> query;
    private final String table;

    // Construct SDK clients per Lambda instance so region resolution happens at runtime.
    private static class Clients {
        final SsmClient ssm = SsmClient.builder()
                .httpClientBuilder(UrlConnectionHttpClient.builder()).build();
        final DynamoDbClient db = DynamoDbClient.builder()
                .httpClientBuilder(UrlConnectionHttpClient.builder()).build();
    }

    public StationsHandler() { this(new Clients()); }

    private StationsHandler(Clients clients) {
        this(System.getenv("WELL_OWNER_SUB"), System.getenv("SERIES_TABLE"),
            () -> clients.ssm.getParameter(p -> p.name(System.getenv("STATION_PARAMETER"))
                    .withDecryption(true)).parameter().value(), request -> clients.db.query(request));
    }

    StationsHandler(String owner, String table, Supplier<String> selection,
                    Function<QueryRequest, QueryResponse> query) {
        this.owner = owner;
        this.table = table;
        this.selection = selection;
        this.query = query;
    }

    @Override public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        JsonNode result;
        try {
            result = handle(JSON.readTree(input));
        } catch (RuntimeException | IOException ignored) {
            result = error(503, "STATIONS_UNAVAILABLE", null);
        }
        JSON.writeValue(output, result);
    }

    JsonNode handle(JsonNode event) {
        var ctx = event.path("requestContext");
        if (!authorized(owner, ctx)) return error(403, "ACCESS_DENIED", null);
        if (!"/stations".equals(event.path("rawPath").asText())) return error(404, "NOT_FOUND", null);
        if (!"GET".equals(ctx.path("http").path("method").asText())) return error(405, "METHOD_NOT_ALLOWED", null);
        var body = JSON.createObjectNode();
        var rows = body.putArray("stations");
        for (String id : new Stations(selection.get()).selectedIds()) {
            var request = QueryRequest.builder().tableName(table)
                    .keyConditionExpression("#s = :series")
                    .expressionAttributeNames(Map.of("#s", "series"))
                    .expressionAttributeValues(Map.of(":series", AttributeValue.fromS(id + "#HOUR")))
                    .scanIndexForward(false).limit(48).build();
            var row = rows.addObject().put("id", id).put("gap", false);
            for (var item : query.apply(request).items()) {
                String quality = item.get("quality").s();
                if ("GAP".equals(quality)) {
                    row.put("gap", true);
                    continue;
                }
                if (!"OBSERVED".equals(quality)) throw new IllegalStateException("INVALID_QUALITY");
                var hour = LocalDateTime.parse(item.get("time").s()).atOffset(ZoneOffset.ofHours(1));
                row.put("time", hour.toString())
                   .put("updated", Instant.parse(item.get("updated").s()).toString())
                   .put("value", new BigDecimal(item.get("value").n()));
                break;
            }
        }
        return response(200, body.toString());
    }
}
