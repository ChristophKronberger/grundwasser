package at.grundwasser.lambda.http;

import at.grundwasser.measurements.ManualMeasurements;
import at.grundwasser.measurements.MeasurementService;
import at.grundwasser.measurements.S3ManualMeasurementStore;
import at.grundwasser.well.S3WellStore;
import at.grundwasser.well.WellException;
import at.grundwasser.well.WellMeasure;

import com.amazonaws.services.lambda.runtime.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Named;
import java.io.*;
import java.time.Clock;
import java.util.function.Supplier;
import static at.grundwasser.lambda.http.GatewayHttp.*;

@Named("measurements")
public final class MeasurementHandler implements RequestStreamHandler {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String owner;
    private final Supplier<MeasurementService> service;

    public MeasurementHandler() {
        this(System.getenv("WELL_OWNER_SUB"), () -> new MeasurementService(
            new S3ManualMeasurementStore(LambdaStorage.s3Client(), System.getenv("MANUAL_BUCKET")),
            ManualMeasurements.profileSource(new S3WellStore(LambdaStorage.s3Client(), System.getenv("WELL_BUCKET"))),
            System.getenv("MANUAL_WELL_ID"), Clock.systemUTC()));
    }

    MeasurementHandler(String owner, Supplier<MeasurementService> service) {
        this.owner = owner;
        this.service = service;
    }

    @Override
    public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        JsonNode result;
        try { result = handle(JSON.readTree(input)); }
        catch (Exception ignored) { result = error(500, "UNAVAILABLE", null); }
        JSON.writeValue(output, result);
    }

    JsonNode handle(JsonNode event) {
        var context = event.path("requestContext");
        if (!authorized(owner, context)) return error(403,"ACCESS_DENIED",null);
        if (!"/measurements".equals(event.path("rawPath").asText())) return error(404,"NOT_FOUND",null);
        try {
            var method = context.path("http").path("method").asText();
            if ("GET".equals(method)) return list(service.get().read());
            if (!"PUT".equals(method)) return error(405,"METHOD_NOT_ALLOWED",null);
            var body = JSON.readTree(event.path("body").asText());
            if (event.path("isBase64Encoded").asBoolean() || !body.isObject() || body.size()!=4)
                return error(422,"INVALID_BODY",null);
            service.get().save(text(body,"mode"), text(body,"date"), text(body,"time"), text(body,"depthM"),
                    header(event,"if-match"), header(event,"if-none-match"));
            return response(204,"");
        } catch (WellException e) {
            return switch (e.code()) {
                case "CONFLICT" -> error(412,e.code(),null);
                case "PRECONDITION_REQUIRED" -> error(428,e.code(),null);
                case "DUPLICATE_DAY","DAY_NOT_FOUND" -> error(409,e.code(),"date");
                case "AMBIGUOUS_LOCAL_TIME","NONEXISTENT_LOCAL_TIME" -> error(422,e.code(),"time");
                case "INVALID_DATE","INVALID_TIME","INVALID_DEPTH","INVALID_MODE","INVALID_PRECONDITION" ->
                    error(422,e.code(),e.field());
                default -> error(503,"UNAVAILABLE",null);
            };
        } catch (IOException ignored) { return error(422,"INVALID_BODY",null); }
        catch (RuntimeException ignored) { return error(503,"UNAVAILABLE",null); }
    }

    private static String text(JsonNode body, String key) {
        return body.path(key).isTextual() ? body.get(key).textValue() : "";
    }

    private static ObjectNode list(MeasurementService.Snapshot snapshot) {
        var body = JSON.createObjectNode();
        var rows = body.putArray("rows");
        for (var item : snapshot.rows()) {
            var view = item.view();
            var row = rows.addObject().put("date",view.date().toString()).put("time",item.reading().timeText())
                    .put("depthM",item.reading().depthText().replace(',', '.')).put("reasonCode",view.reasonCode());
            measure(row,"waterCm",view.waterCm());
            measure(row,"usableCm",view.usableCm());
            measure(row,"pumpCoverCm",view.pumpCoverCm());
            measure(row,"suctionCoverCm",view.suctionCoverCm());
            measure(row,"changeCm",item.change());
        }
        var result = response(200,body.toString());
        if (snapshot.etag()!=null) result.withObject("/headers").put("ETag",snapshot.etag());
        return result;
    }

    private static void measure(ObjectNode row, String name, WellMeasure value) {
        if (value.isUnknown()) row.putNull(name);
        else row.putObject(name).put("min",value.min()).put("max",value.max())
                .put("estimated",value.isEstimated()).put("interval",value.interval());
    }
}
