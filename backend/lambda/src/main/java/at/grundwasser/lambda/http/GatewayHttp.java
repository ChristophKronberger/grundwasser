package at.grundwasser.lambda.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Locale;

/** API Gateway v2 conventions shared by the protected endpoints. */
final class GatewayHttp {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private GatewayHttp() {}

    static boolean authorized(String owner, JsonNode context) {
        var claims = context.path("authorizer").path("jwt").path("claims");
        return owner != null && !owner.isBlank() && owner.equals(claims.path("sub").textValue())
                && "access".equals(claims.path("token_use").textValue());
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

    static ObjectNode response(int code, String body) {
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
