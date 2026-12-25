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

    JsonNode publicSeries(String path, JsonNode params) {
        return new StationSeries(table, selection, query).read(path,params,false);
    }

    JsonNode handle(JsonNode event) {
        var ctx = event.path("requestContext");
        if (!authorized(owner, ctx)) return error(403, "ACCESS_DENIED", null);
        String path = event.path("rawPath").asText();
        if (path.equals("/stations/coverage") || path.equals("/stations/series")) {
            if (!"GET".equals(ctx.path("http").path("method").asText())) return error(405,"METHOD_NOT_ALLOWED",null);
            return new StationSeries(table, selection, query).read(path, event.path("queryStringParameters"));
        }
        if (!"/stations".equals(path) && !"/stations/history".equals(path)) return error(404, "NOT_FOUND", null);
        if (!"GET".equals(ctx.path("http").path("method").asText())) return error(405, "METHOD_NOT_ALLOWED", null);
        if (path.equals("/stations/history")) return history(event.path("queryStringParameters"));
        return latest();
    }

    JsonNode latest() {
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
    private JsonNode history(JsonNode params) {
        YearMonth from, to;
        try {
            String start = params.path("from").asText();
            String end = params.path("to").asText();
            if (params.size()!=2 || !start.matches("[0-9]{4}-[0-9]{2}") || !end.matches("[0-9]{4}-[0-9]{2}"))
                throw new DateTimeException("format");
            from = YearMonth.parse(start);
            to = YearMonth.parse(end);
            if (from.isAfter(to) || !to.isBefore(from.plusMonths(120))) throw new DateTimeException("range");
        } catch (DateTimeException invalid) {
            return error(400,"INVALID_WINDOW",null);
        }
        var body = JSON.createObjectNode().put("source","eHYD").put("resolution","MONTH").put("unit","m ü.A.");
        var stations = body.putArray("stations");
        for (String id : new Stations(selection.get()).selectedIds()) {
            var station = stations.addObject().put("id",id);
            var months = station.putArray("months");
            var coverage = station.putArray("coverage");
            var values = new HashMap<YearMonth,Map<String,AttributeValue>>();
            var request = QueryRequest.builder().tableName(table)
                    .keyConditionExpression("#s = :s AND #t BETWEEN :a AND :b")
                    .expressionAttributeNames(Map.of("#s","series","#t","time"))
                    .expressionAttributeValues(Map.of(":s",AttributeValue.fromS(id+"#MONTH"),
                            ":a",AttributeValue.fromS(from.atDay(1).atStartOfDay().toString()),
                            ":b",AttributeValue.fromS(to.atDay(1).atStartOfDay().toString())));
            QueryResponse page;
            do {
                page = query.apply(request.build());
                for (var item : page.items())
                    values.put(YearMonth.from(LocalDateTime.parse(item.get("time").s())),item);
                request.exclusiveStartKey(page.lastEvaluatedKey());
            } while (!page.lastEvaluatedKey().isEmpty());
            for (var m=from; !m.isAfter(to); m=m.plusMonths(1)) {
                var point = months.addObject().put("month",m.toString());
                var item = values.get(m);
                if (item==null) {
                    point.put("quality","MISSING");
                    continue;
                }
                coverage.add(m.toString());
                point.put("quality",item.get("quality").s()).put("retrieved",item.get("updated").s())
                        .put("status",item.get("status").s());
                if (item.containsKey("value")) point.put("value",new BigDecimal(item.get("value").n()));
            }
        }
        return response(200,body.toString());
    }
}
