package at.grundwasser.lambda.http;

import at.grundwasser.measurements.ManualMeasurements;
import at.grundwasser.measurements.MeasurementService;
import at.grundwasser.well.WellException;
import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellProfile;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static at.grundwasser.measurements.ManualMeasurements.*;

class MeasurementHandlerTest {
    static final ObjectMapper JSON = new ObjectMapper();
    static final Clock CLOCK = Clock.systemUTC();
    static final String DATE = "2032-06-08";
    static class Memory implements Store {
        Stored data;
        int writes;
        boolean race;
        public Optional<Stored> read() { return Optional.ofNullable(data); }
        public void create(Series s) {
            if (race || data != null) throw new WellException("CONFLICT");
            data = new Stored(s, "v" + ++writes);
        }
        public void replace(Series s, String tag) {
            if (race || !data.eTag().equals(tag)) throw new WellException("CONFLICT");
            data = new Stored(s, "v" + ++writes);
        }
    }
    final Memory db = new Memory();
    Optional<ProfileRevision> profile = Optional.empty();
    final MeasurementService service = new MeasurementService(db, () -> profile, "TEST", CLOCK);
    final MeasurementHandler api = new MeasurementHandler("owner", () -> service);

    ObjectNode event(String method) {
        var e = JSON.createObjectNode().put("rawPath","/measurements");
        var c = e.putObject("requestContext");
        c.putObject("http").put("method",method);
        c.putObject("authorizer").putObject("jwt").putObject("claims").put("sub","owner").put("token_use","access");
        return e;
    }
    JsonNode put(String mode, String date, String time, String depth, String tag) {
        var e = event("PUT");
        e.put("body", JSON.createObjectNode().put("mode",mode).put("date",date)
                .put("time",time).put("depthM",depth).toString());
        if (tag != null) e.putObject("headers").put(tag.equals("*") ? "If-None-Match" : "If-Match",tag);
        return api.handle(e);
    }
    void status(int expected, JsonNode result) {
        assertEquals(expected,result.path("statusCode").asInt(),result.toString());
        assertEquals("no-store",result.at("/headers/Cache-Control").asText());
    }
    @Test void accessBeforeStorage() {
        var denied = new MeasurementHandler("owner", () -> {throw new AssertionError();});
        for (String method : List.of("GET","PUT")) {
            for (String field : List.of("sub","token_use")) {
                var e = event(method);
                ((ObjectNode)e.at("/requestContext/authorizer/jwt/claims")).put(field,"foreign");
                status(403,denied.handle(e));
            }
            var empty = event(method);
            ((ObjectNode)empty.path("requestContext")).remove("authorizer");
            status(403,denied.handle(empty));
        }
    }
    @Test void emptyAndFailure() {
        var result = api.handle(event("GET"));
        status(200,result);
        assertEquals("{\"rows\":[]}",result.path("body").asText());
        var broken = new MeasurementHandler("owner", () -> {throw new RuntimeException("PRIVATE-MARKER");});
        var failed = broken.handle(event("GET"));
        status(503,failed);
        assertFalse(failed.toString().contains("PRIVATE-MARKER"));
    }
    @Test void validateAndProtectWrites() {
        status(428,put("create",DATE,"11:15","6",null));
        for (var invalid : List.of("2026-03-29","2026-10-25"))
            status(422,put("create",invalid,"02:30","6","*"));
        var result = put("create",DATE,"11:15","-23.987","*");
        status(422,result);
        assertFalse(result.toString().contains("23.987"));
        status(409,put("correct",DATE,"11:15","6","*"));
        db.race = true;
        status(412,put("create",DATE,"11:15","6","*"));
        assertNull(db.data);
    }
    @Test void correctionsAndHistory() throws Exception {
        status(204,put("create",DATE,"11:15","6,20","*"));
        status(412,put("create",DATE,"11:15","6","*"));
        status(409,put("create",DATE,"11:15","6","v1"));
        status(204,put("correct",DATE,"11:16","6.2","v1"));
        status(204,put("correct",DATE,"11:16","6.3","v2"));
        status(204,put("correct",DATE,"11:16","6.30","v3"));
        assertEquals(3,db.writes);
        assertEquals(3,db.data.series().days().get(0).revisions().size());
        status(204,put("create","2032-06-01","09:00","6","v3"));
        var result = api.handle(event("GET"));
        status(200,result);
        assertEquals("v4",result.at("/headers/ETag").asText());
        var rows = JSON.readTree(result.get("body").asText()).get("rows");
        assertEquals(2,rows.size());
        assertEquals(DATE,rows.at("/0/date").asText());
        assertEquals("6.3",rows.at("/0/depthM").asText());
        assertTrue(rows.at("/0/usableCm").isNull());
        db.race = true;
        status(412,put("correct",DATE,"11:16","7","v4"));
    }
    @Test void readUpdatedProfileWithoutRewritingSeries() throws Exception {
        status(204,put("create",DATE,"11:15","6.20","*"));
        for (String depth : List.of("6.80","7.00")) {
            var phase = new WellProfile.WellState(LocalDate.of(2030,1,1),"test","Schachtbrunnen",null,
                "A","PRIVATE-MARKER",WellMeasure.measured(BigDecimal.TEN),null,
                WellMeasure.measured(new BigDecimal(depth)),null,null,null,null);
            profile = Optional.of(new ProfileRevision("id",new WellProfile(1,"TEST",List.of(phase))));
            var reply = api.handle(event("GET"));
            assertFalse(reply.toString().contains("PRIVATE-MARKER"));
            assertEquals(depth.equals("6.80") ? 60 : 80, JSON.readTree(reply.get("body").asText()).at("/rows/0/usableCm/min").asInt());
        }
        assertEquals(1,db.writes);
    }
    @Test void csvAndApiShareHistory(@TempDir Path temp) throws Exception {
        Path csv = temp.resolve("test.csv");
        Files.writeString(csv, HEADER+"\n08.06.2032;11:15;6,20");
        cli("import",csv);
        status(204,put("correct",DATE,"11:16","6.30","v1"));
        Path history = temp.resolve("history.json");
        cli("history",history);
        var revisions = parseJson(Files.readString(history)).days().get(0).revisions();
        assertEquals(2,revisions.size());
        assertEquals("6,20",revisions.get(0).depthText());
        assertEquals("6,30",revisions.get(1).depthText());
        assertEquals("pegel",revisions.get(1).source());
        Path result = temp.resolve("current.json");
        cli("query",result);
        assertEquals(6.3, JSON.readTree(Files.readString(result)).at("/0/depthMetres").doubleValue());
        Files.writeString(csv, HEADER+"\n08.06.2032;12:15;6,21");
        cli("import",csv);
        status(412,put("correct",DATE,"11:17","6.10","v2"));
        assertEquals(3,db.writes);
    }

    private void cli(String command, Path file) {
        var captured = new java.io.ByteArrayOutputStream();
        try (var log = new java.io.PrintStream(captured)) {
            assertEquals(0, ManualMeasurements.run(new String[]{command,file.toString()},
                    Map.of("MANUAL_WELL_ID","TEST"),log,log,()->db,CLOCK,Optional::empty));
        }
        assertFalse(captured.toString().contains("08.06.2032"));
        assertFalse(captured.toString().contains("6,20"));
    }

    @Test void publicViewDoesNotExposeProfileOrRevision() throws Exception {
        service.save("create",DATE,"11:45","3.45",null,"*");
        var reader = new PublicReadHandler(() -> service, () -> {throw new AssertionError();});
        for(String path : List.of("/well","/public/well","/public/stations/history","/measurements"))
            assertEquals(404,reader.handle(event("GET").put("rawPath",path)).path("statusCode").asInt());
        assertEquals(405,reader.handle(event("PUT").put("rawPath","/public/measurements")).path("statusCode").asInt());
        var request=event("GET").put("rawPath","/public/measurements");
        ((ObjectNode)request.path("requestContext")).remove("authorizer");
        var result=reader.handle(request);
        assertFalse(result.path("headers").has("ETag"));
        var row=JSON.readTree(result.get("body").asText()).at("/rows/0");
        assertEquals("11:45",row.path("time").asText());
        assertEquals("3.45",row.path("depthM").asText());
        assertEquals(10,row.size());
        assertFalse(row.has("wellId"));
        assertEquals(1,db.writes);
    }
}
