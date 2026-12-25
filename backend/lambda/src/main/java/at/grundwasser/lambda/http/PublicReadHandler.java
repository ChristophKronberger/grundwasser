package at.grundwasser.lambda.http;

import at.grundwasser.measurements.*;
import at.grundwasser.well.*;
import com.amazonaws.services.lambda.runtime.*;
import com.fasterxml.jackson.databind.*;
import jakarta.inject.Named;
import java.io.*;
import java.time.*;
import java.util.function.Supplier;
import static at.grundwasser.lambda.http.GatewayHttp.*;

@Named("public-read")
public final class PublicReadHandler implements RequestStreamHandler {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final Supplier<MeasurementService> measurements;
    private final Supplier<StationsHandler> stations;

    private static class Readers {
        static final StationsHandler STATIONS = new StationsHandler();
    }

    public PublicReadHandler() {
        this(() -> new MeasurementService(
            new S3ManualMeasurementStore(LambdaStorage.s3Client(), System.getenv("MANUAL_BUCKET")),
            ManualMeasurements.profileSource(new S3WellStore(LambdaStorage.s3Client(), System.getenv("WELL_BUCKET"))),
            System.getenv("MANUAL_WELL_ID"), Clock.systemUTC()), () -> Readers.STATIONS);
    }

    PublicReadHandler(Supplier<MeasurementService> measurements, Supplier<StationsHandler> stations) {
        this.measurements = measurements;
        this.stations = stations;
    }

    @Override public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        JsonNode result;
        try { result = handle(JSON.readTree(input)); }
        catch (RuntimeException | IOException e) { result = error(503,"UNAVAILABLE",null); }
        JSON.writeValue(output,result);
    }

    JsonNode handle(JsonNode event) throws IOException {
        if (!"GET".equals(event.at("/requestContext/http/method").asText()))
            return error(405,"METHOD_NOT_ALLOWED",null);
        String path = event.path("rawPath").asText();
        return switch (path) {
            case "/public/measurements" -> rows(measurements.get());
            case "/public/stations" -> stations.get().latest();
            case "/public/stations/coverage", "/public/stations/series" ->
                stations.get().publicSeries(path.substring("/public".length()),event.path("queryStringParameters"));
            default -> error(404,"NOT_FOUND",null);
        };
    }

    private JsonNode rows(MeasurementService source) throws IOException {
        var profile = source.profiles().current();
        var service = new MeasurementService(source.store(), () -> profile, source.wellId(),source.clock());
        var snapshot = service.read();
        var today = LocalDate.now(source.clock().withZone(ZoneId.of("Europe/Vienna")));
        var since = profile.map(p -> new WellTimeline(p.profile()).select(today))
                .filter(WellTimeline.Selection::isFound).map(s -> s.state().validFrom());
        var body = JSON.createObjectNode();
        var rows = body.putArray("rows");
        var readings = JSON.readTree(MeasurementHandler.list(snapshot).path("body").asText()).path("rows");
        for (var reading : readings) {
            var row = rows.addObject();
            for (String field : new String[]{"date","time","depthM","waterCm","usableCm","pumpCoverCm",
                    "suctionCoverCm","changeCm","reasonCode"}) row.set(field,reading.get(field));
            row.put("currentPhase",since.isPresent() && !LocalDate.parse(row.get("date").asText()).isBefore(since.get()));
        }
        return response(200,body.toString());
    }
}
