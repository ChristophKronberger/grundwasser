package at.grundwasser.lambda.http;

import at.grundwasser.importer.Stations;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.*;
import software.amazon.awssdk.services.dynamodb.model.*;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS;
import static at.grundwasser.lambda.http.GatewayHttp.*;

record StationSeries(String table, Supplier<String> selection, Function<QueryRequest, QueryResponse> query) {
    JsonNode read(String path, JsonNode params) {
        return read(path,params,true);
    }
    JsonNode read(String path, JsonNode params, boolean includeHistory) {
        boolean coverage = path.endsWith("/coverage");
        LocalDate from = null, to = null;
        if (coverage) {
            if (params.size()!=0) return error(400,"INVALID_WINDOW",null);
        } else {
            try {
                from = LocalDate.parse(params.path("from").asText());
                to = LocalDate.parse(params.path("to").asText());
                if (params.size()!=2 || from.getYear()<1 || to.getYear()>9999 ||
                        from.isAfter(to) || to.isAfter(from.plusDays(30)))
                    return error(400,"INVALID_WINDOW",null);
            } catch (DateTimeException invalid) {
                return error(400,"INVALID_WINDOW",null);
            }
        }
        var body = JsonNodeFactory.instance.objectNode().put("offset","+01:00");
        var stations = body.putArray("stations");
        for (String id : new Stations(selection.get()).selectedIds()) {
            var station = stations.addObject().put("id",id);
            if (coverage) {
                for (String resolution : includeHistory ? List.of("HOUR","DAY","MONTH") : List.of("HOUR","DAY")) {
                    String key = id+"#"+resolution;
                    String first = edge(key,true);
                    if (first!=null) station.putObject(resolution).put("first",first).put("last",edge(key,false));
                }
            } else {
                var days = new TreeMap<String,List<ObjectNode>>();
                for (String resolution : List.of("HOUR","DAY"))
                    collect(id,resolution,from,to,days);
                var points = station.putArray("points");
                days.values().forEach(points::addAll);
            }
        }
        return response(200,body.toString());
    }

    private String edge(String key, boolean forward) {
        var request = QueryRequest.builder().tableName(table).limit(16).scanIndexForward(forward)
                .keyConditionExpression("#s = :s").expressionAttributeNames(Map.of("#s","series"))
                .expressionAttributeValues(Map.of(":s",fromS(key)));
        QueryResponse page;
        do {
            page = query.apply(request.build());
            for (var item : page.items())
                if (item.containsKey("value")) return item.get("time").s();
            request.exclusiveStartKey(page.lastEvaluatedKey());
        } while (!page.lastEvaluatedKey().isEmpty());
        return null;
    }

    private void collect(String id, String resolution, LocalDate from, LocalDate to,
                         Map<String,List<ObjectNode>> days) {
        var request = QueryRequest.builder().tableName(table)
                .keyConditionExpression("#s = :s AND #t BETWEEN :a AND :b")
                .expressionAttributeNames(Map.of("#s","series","#t","time"))
                .expressionAttributeValues(Map.of(":s",fromS(id+"#"+resolution),
                        ":a",fromS(from+"T00:00"),":b",fromS(to+"T23:59")));
        QueryResponse page;
        do {
            page = query.apply(request.build());
            for (var item : page.items()) {
                String time = item.get("time").s();
                var point = JsonNodeFactory.instance.objectNode().put("time",time)
                        .put("resolution",resolution).put("quality",item.get("quality").s())
                        .put("hours",Integer.parseInt(item.get("hours").n()));
                if (item.containsKey("value")) point.put("value",new BigDecimal(item.get("value").n()));
                var day = days.computeIfAbsent(time.substring(0,10),k -> new ArrayList<>());
                // A compacted day takes precedence over any remaining hours.
                if (resolution.equals("DAY")) day.clear();
                day.add(point);
            }
            request.exclusiveStartKey(page.lastEvaluatedKey());
        } while (!page.lastEvaluatedKey().isEmpty());
    }
}
