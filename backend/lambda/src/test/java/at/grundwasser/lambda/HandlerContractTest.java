package at.grundwasser.lambda;

import at.grundwasser.lambda.http.MeasurementHandler;
import at.grundwasser.lambda.http.WellProfileHandler;
import at.grundwasser.lambda.importer.ScheduledImport;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Named;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HandlerContractTest {
    @Test
    void keepsDeploymentNames() {
        assertEquals("scheduled-import", ScheduledImport.class.getAnnotation(Named.class).value());
        assertEquals("well-profile", WellProfileHandler.class.getAnnotation(Named.class).value());
        assertEquals("measurements", MeasurementHandler.class.getAnnotation(Named.class).value());
    }

    @Test
    void privateEntryPointsDenyAnonymousStreamsWithoutAwsCredentials() throws Exception {
        for (RequestStreamHandler handler : new RequestStreamHandler[]{new WellProfileHandler(), new MeasurementHandler()}) {
            var output = new ByteArrayOutputStream();
            handler.handleRequest(new ByteArrayInputStream("{}".getBytes(StandardCharsets.UTF_8)), output, null);
            var result = new ObjectMapper().readTree(output.toByteArray());
            assertEquals(403, result.path("statusCode").asInt());
            assertEquals("no-store", result.at("/headers/Cache-Control").asText());
        }
    }
}
