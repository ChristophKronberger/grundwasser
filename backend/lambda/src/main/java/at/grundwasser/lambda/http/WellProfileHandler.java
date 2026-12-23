package at.grundwasser.lambda.http;

import at.grundwasser.well.S3WellStore;
import at.grundwasser.well.WellException;
import at.grundwasser.well.WellJson;
import at.grundwasser.well.WellProfileEditor;
import at.grundwasser.well.WellStore;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Named;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.time.Clock;
import java.util.function.Supplier;
import static at.grundwasser.lambda.http.GatewayHttp.*;

/** Private HTTP API. The gateway must validate the JWT before invoking this handler. */
@Named("well-profile")
public final class WellProfileHandler implements RequestStreamHandler {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final String owner;
    private final Clock clock;
    private final Supplier<WellStore> store;

    public WellProfileHandler() {
        this(System.getenv("WELL_OWNER_SUB"), Clock.systemUTC(), () -> new S3WellStore(
                LambdaStorage.s3Client(), System.getenv("WELL_BUCKET")));
    }

    WellProfileHandler(String owner, Clock clock, Supplier<WellStore> store) {
        this.owner = owner;
        this.clock = clock;
        this.store = store;
    }

    @Override
    public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        JsonNode response;
        try {
            response = handle(MAPPER.readTree(input));
        } catch (Exception ignored) {
            response = error(500, "PROFILE_UNAVAILABLE", null);
        }
        MAPPER.writeValue(output, response);
    }

    JsonNode handle(JsonNode event) {
        var requestContext = event.path("requestContext");
        if (!authorized(owner, requestContext)) {
            return error(403, "ACCESS_DENIED", null);
        }
        var method = requestContext.path("http").path("method").asText();
        if (!"/well".equals(event.path("rawPath").asText())) return error(404, "NOT_FOUND", null);
        if (!"GET".equals(method) && !"PUT".equals(method)) return error(405, "METHOD_NOT_ALLOWED", null);
        try {
            var storage = store.get();
            if ("GET".equals(method)) {
                var current = storage.readCurrent();
                if (current.isEmpty()) return error(404, "PROFILE_NOT_FOUND", null);
                var snapshot = current.get();
                if (snapshot.eTag() == null || snapshot.eTag().isBlank()) return error(503, "PROFILE_UNAVAILABLE", null);
                var response = response(200, WellJson.writeEditableProfile(snapshot.revision().profile(), clock));
                response.withObject("/headers").put("ETag", snapshot.eTag());
                return response;
            }
            return put(event, storage);
        } catch (RuntimeException ignored) {
            return error(503, "PROFILE_UNAVAILABLE", null);
        }
    }

    private JsonNode put(JsonNode event, WellStore storage) {
        var ifMatch = header(event, "if-match");
        var ifNoneMatch = header(event, "if-none-match");
        if (ifMatch == null && ifNoneMatch == null) return error(428, "PRECONDITION_REQUIRED", null);
        if (ifNoneMatch != null && (!"*".equals(ifNoneMatch) || ifMatch != null)
                || "*".equals(ifMatch)) return error(422, "INVALID_PRECONDITION", null);
        WellJson.EditRequest request;
        try {
            if (event.path("isBase64Encoded").asBoolean()) return error(422, "INVALID_JSON", null);
            request = WellJson.parseEditRequest(event.path("body").asText(null));
        } catch (WellException e) {
            return error(422, e.code(), e.field());
        }
        if ("create".equals(request.action()) != (ifNoneMatch != null)) {
            return error(422, "INVALID_PRECONDITION", null);
        }
        try {
            WellProfileEditor.save(storage, request, ifMatch, clock);
            return response(204, "");
        } catch (WellException e) {
            return switch (e.code()) {
                case "CONFLICT" -> error(412, e.code(), null);
                case "DUPLICATE_DATE" -> error(409, e.code(), e.field());
                case "PROFILE_UNAVAILABLE" -> error(503, e.code(), null);
                default -> error(422, e.code(), e.field());
            };
        }
    }
}
