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
}
