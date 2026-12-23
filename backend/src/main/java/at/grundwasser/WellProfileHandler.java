package at.grundwasser;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Named;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.time.Clock;
import java.util.Locale;
import java.util.function.Supplier;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

/** Private HTTP API. The gateway must validate the JWT before invoking this handler. */
@Named("well-profile")
public final class WellProfileHandler implements RequestStreamHandler {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static S3Client client;
    private final String owner;
    private final Clock clock;
    private final Supplier<WellStore> store;

    public WellProfileHandler() {
        this(System.getenv("WELL_OWNER_SUB"), Clock.systemUTC(), () -> new S3WellStore(
                s3Client(), System.getenv("WELL_BUCKET")));
    }

    private static synchronized S3Client s3Client() {
        if (client == null) {
            client = S3Client.builder().httpClientBuilder(UrlConnectionHttpClient.builder()).build();
        }
        return client;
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

    static boolean authorized(String owner, JsonNode context) {
        var claims = context.path("authorizer").path("jwt").path("claims");
        return owner != null && !owner.isBlank() && owner.equals(claims.path("sub").textValue())
                && "access".equals(claims.path("token_use").textValue());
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
        var snapshot = storage.readCurrent();
        if (ifNoneMatch != null ? snapshot.isPresent()
                : snapshot.isEmpty() || !ifMatch.equals(snapshot.get().eTag())) {
            return error(412, "CONFLICT", null);
        }

        snapshot.ifPresent(current -> WellValidator.validate(current.revision().profile()));
        WellProfile next;
        try {
            next = WellProfileEditor.change(snapshot, request);
        } catch (WellException e) {
            return error("DUPLICATE_DATE".equals(e.code()) ? 409 : 422, e.code(), e.field());
        }
        try {
            WellImporter.importProfile(storage, next, clock, snapshot, preview -> {});
        } catch (WellException e) {
            if ("CONFLICT".equals(e.code())) return error(412, "CONFLICT", null);
            return error(503, "PROFILE_UNAVAILABLE", null);
        }
        return response(204, "");
    }

    static String header(JsonNode event, String key) {
        var headers = event.path("headers").fields();
        while (headers.hasNext()) {
            var entry = headers.next();
            if (entry.getKey().toLowerCase(Locale.ROOT).equals(key)) {
                return entry.getValue().asText();
            }
        }
        return null;
    }

    static com.fasterxml.jackson.databind.node.ObjectNode response(int code, String body) {
        var response = MAPPER.createObjectNode();
        response.put("statusCode", code);
        var headers = response.putObject("headers");
        headers.put("Content-Type", "application/json");
        headers.put("Cache-Control", "no-store");
        response.put("body", body);
        return response;
    }

    static JsonNode error(int status, String code, String field) {
        var body = MAPPER.createObjectNode().put("code", code);
        if (field != null) body.put("field", field);
        return response(status, body.toString());
    }
}
