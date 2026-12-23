package at.grundwasser.lambda.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import at.grundwasser.well.WellStore;
import at.grundwasser.well.WellJson.WellRevision;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class WellProfileHandlerTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String MARKER = "SYNTHETIC-PRIVATE-MARKER";
    private static ObjectNode event(String method, String account, String tokenUse) {
        var event = MAPPER.createObjectNode();
        event.put("rawPath", "/well");
        event.putObject("headers");
        var context = event.putObject("requestContext");
        context.putObject("http").put("method", method);
        context.putObject("authorizer").putObject("jwt").putObject("claims")
                .put("sub", account).put("token_use", tokenUse);
        return event;
    }

    private static int status(JsonNode response) {
        assertEquals("no-store", response.path("headers").path("Cache-Control").asText());
        return response.path("statusCode").asInt();
    }

    private static ObjectNode write(String action, String date) {
        var event = event("PUT", "owner", "access");
        event.put("body", """
                {"action":"%s","phase":{"gueltigAb":"%s","grund":"%s","bauart":"Test",
                "messpunktBeschreibung":"Testmesspunkt","tiefe":{"qualitaet":"gemessen","wert":8}}}
                """.formatted(action, date, MARKER));
        return event;
    }

    @Test
    void rejectsWrongIdentityTokenTypeOrMissingConfigurationBeforeStoreAccess() {
        var reads = new AtomicInteger();
        for (String owner : new String[]{null, "", "owner"}) {
            var handler = new WellProfileHandler(owner, Clock.systemUTC(), () -> {
                reads.incrementAndGet();
                throw new AssertionError("Unexpected store access");
            });
            if (!"owner".equals(owner)) assertEquals(403, status(handler.handle(event("GET", "owner", "access"))));
            assertEquals(403, status(handler.handle(event("GET", "other", "access"))));
            assertEquals(403, status(handler.handle(event("PUT", "owner", "id"))));
            assertEquals(403, status(handler.handle(event("GET", null, null))));
        }
        assertEquals(0, reads.get());
    }

    @Test
    void handlesMissingProfileConditionalCreateAndUpdateConflicts() {
        var store = new MemoryStore();
        var handler = new WellProfileHandler("owner", Clock.systemUTC(), () -> store);
        var get = event("GET", "owner", "access");
        assertEquals(404, status(handler.handle(get)));
        var create = write("create", "2030-01-01");
        assertEquals(428, status(handler.handle(create)));
        create.withObject("/headers").put("If-None-Match", "*");
        assertEquals(204, status(handler.handle(create)));
        assertEquals(412, status(handler.handle(create)));
        var read = handler.handle(get);
        assertEquals(200, status(read));
        String etag = read.path("headers").path("ETag").asText();
        assertFalse(etag.isBlank());
        var add = write("add", "2030-01-01");
        add.withObject("/headers").put("If-Match", etag);
        var duplicate = handler.handle(add);
        assertEquals(409, status(duplicate));
        assertFalse(duplicate.toString().contains(MARKER));
        var newPhase = write("add", "2032-03-01");
        newPhase.withObject("/headers").put("If-Match", etag);
        assertEquals(204, status(handler.handle(newPhase)));
        assertEquals(412, status(handler.handle(newPhase)));
        assertEquals(2, store.writeCount);
    }

    @Test
    void returnsNeutralErrorsOnInvalidBodyAndStorageFailure() {
        var store = new MemoryStore();
        var handler = new WellProfileHandler("owner", Clock.systemUTC(), () -> store);
        var event = write("create", "2030-01-01");
        event.withObject("/headers").put("if-none-match", "*");
        event.put("body", MARKER);
        var response = handler.handle(event);
        assertEquals(422, status(response));
        assertFalse(response.toString().contains(MARKER));
        assertEquals(0, store.writeCount);
        var failure = new WellProfileHandler("owner", Clock.systemUTC(), () -> {
            throw new IllegalStateException(MARKER);
        });
        var unavailable = failure.handle(event("GET", "owner", "access"));
        assertEquals(503, status(unavailable));
        assertFalse(unavailable.toString().contains(MARKER));
    }

    private static final class MemoryStore implements WellStore {
        private StoredWell current;
        private int writeCount;

        public Optional<StoredWell> readCurrent() { return Optional.ofNullable(current); }
        public Optional<StoredWell> readVersion(String id) { throw new AssertionError(); }
        public List<VersionInfo> listVersions() { throw new AssertionError(); }

        public String writeIfAbsent(WellRevision revision) {
            assertNull(current);
            return write(revision);
        }

        public String writeIfMatch(WellRevision revision, String tag) {
            assertEquals(current.eTag(), tag);
            return write(revision);
        }

        private String write(WellRevision revision) {
            String id = "v" + ++writeCount;
            current = new StoredWell(id, id, revision);
            return id;
        }
    }
}
