package at.grundwasser.lambda.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.*;
import static org.junit.jupiter.api.Assertions.*;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.*;

class StationsHandlerTest {
    private final ObjectMapper json = new ObjectMapper();
    private final String event = """
        {"rawPath":"/stations","queryStringParameters":{"id":"999999"},
         "requestContext":{"http":{"method":"GET"},"authorizer":{"jwt":{"claims":{"sub":"test","token_use":"access"}}}}}
        """;

    @Test void deniesBeforeReading() throws Exception {
        var handler = new StationsHandler("test","table", () -> fail(), q -> fail());
        for (String bad : List.of("{}", event.replace("test","other"), event.replace("access","id"))) {
            assertEquals(403, handler.handle(json.readTree(bad)).get("statusCode").asInt());
        }
        assertEquals(405, handler.handle(json.readTree(event.replace("GET","PUT"))).get("statusCode").asInt());
    }

    @Test void usesOnlySelectedHoursAndKeepsZeroAfterGap() throws Exception {
        var ids = new ArrayList<String>();
        var handler = new StationsHandler("test","table", () -> "000002,000001,000001", q -> {
            assertEquals(48, q.limit());
            assertFalse(q.scanIndexForward());
            ids.add(q.expressionAttributeValues().get(":series").s());
            if (ids.size() == 2) return QueryResponse.builder().build();
            return QueryResponse.builder().items(List.of(Map.of("quality",fromS("GAP")),
                Map.of("quality",fromS("OBSERVED"),"time",fromS("2032-07-01T12:00"),
                    "updated",fromS("2032-07-01T11:10:00Z"),"value",fromN("0")))).build();
        });
        var result = handler.handle(json.readTree(event));
        assertEquals(List.of("000001#HOUR","000002#HOUR"),ids);
        assertEquals("no-store", result.at("/headers/Cache-Control").asText());
        var rows = json.readTree(result.get("body").asText()).get("stations");
        assertTrue(rows.get(0).get("gap").asBoolean());
        assertEquals("2032-07-01T12:00+01:00", rows.at("/0/time").asText());
        assertEquals("0",rows.at("/0/value").asText());
        assertFalse(rows.get(1).has("value"));
    }

    @Test void failureDoesNotExposeSelection() throws Exception {
        var handler = new StationsHandler("test","table", () -> "000001", q -> {throw new RuntimeException("PRIVATE");});
        var out = new ByteArrayOutputStream();
        handler.handleRequest(new ByteArrayInputStream(event.getBytes()),out,null);
        assertEquals(503,json.readTree(out.toByteArray()).get("statusCode").asInt());
        assertFalse(out.toString().contains("PRIVATE"));
        assertFalse(out.toString().contains("000001"));
    }
    private String history(String params) {
        return event.replace("/stations","/stations/history").replace("{\"id\":\"999999\"}",params);
    }
    @Test void window() throws Exception {
        var reader = new StationsHandler("test","table",()->"000001",q->QueryResponse.builder().build());
        var valid = history("{\"from\":\"2020-01\",\"to\":\"2029-12\"}");
        var result = reader.handle(json.readTree(valid));
        assertEquals(200,result.path("statusCode").asInt());
        assertEquals(0,json.readTree(result.path("body").asText()).at("/stations/0/coverage").size());
        var guarded = new StationsHandler("test","table",()->fail("selection"),q->fail("query"));
        for (String bad : List.of(history("{}"),history("{\"id\":1}"),valid.replace("2029-12","2030-01"),
                valid.replace("2029-12","2019-12"),valid.replace("2029-12","2029-13"),
                valid.replace("\"from\"","\"id\":1,\"from\"")))
            assertEquals(400,guarded.handle(json.readTree(bad)).get("statusCode").asInt());
        for (String bad : List.of(valid.replace("test","other"),valid.replace("access","id"),"{}"))
            assertEquals(403,guarded.handle(json.readTree(bad)).get("statusCode").asInt());
    }
    @Test void pages() throws Exception {
        var reader = new StationsHandler("test","table",()->"000001",q->{
            assertEquals("000001#MONTH",q.expressionAttributeValues().get(":s").s());
            var page = QueryResponse.builder();
            var point = new HashMap<>(Map.of("updated",fromS("2032-05-01T10:00:00Z"),"status",fromS("ok")));
            if (q.exclusiveStartKey().isEmpty()) {
                page.lastEvaluatedKey(Map.of("series",fromS("000001#MONTH")));
                point.put("time",fromS("2032-01-01T00:00"));
                point.put("quality",fromS("SOURCE"));
                point.put("value",fromN("0"));
            } else {
                point.put("time",fromS("2032-02-01T00:00"));
                point.put("quality",fromS("GAP"));
            }
            return page.items(List.of(point)).build();
        });
        var result = reader.handle(json.readTree(history("{\"from\":\"2032-01\",\"to\":\"2032-03\"}")));
        assertEquals("no-store",result.at("/headers/Cache-Control").asText());
        var months = json.readTree(result.path("body").asText()).at("/stations/0/months");
        assertEquals("0",months.at("/0/value").asText());
        assertEquals("GAP",months.at("/1/quality").asText());
        assertEquals("MISSING",months.at("/2/quality").asText());
        assertFalse(months.get(2).has("retrieved"));
    }
}
