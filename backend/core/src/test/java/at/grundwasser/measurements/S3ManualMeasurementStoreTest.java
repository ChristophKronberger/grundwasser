package at.grundwasser.measurements;

import at.grundwasser.well.WellException;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

class S3ManualMeasurementStoreTest {
    @Test void conditionalWritesAndReadErrorsThroughCli() throws Exception {
        class Fake {
            String body, eTag;
            int writes;
            boolean deny;
            S3Client client() {
                return (S3Client) Proxy.newProxyInstance(S3Client.class.getClassLoader(),
                        new Class<?>[]{S3Client.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "listObjectsV2" -> {
                            assertEquals(S3ManualMeasurementStore.KEY, ((ListObjectsV2Request) args[0]).prefix());
                            return ListObjectsV2Response.builder().contents(body == null ? List.of() :
                                    List.of(S3Object.builder().key(S3ManualMeasurementStore.KEY).build())).build();
                        }
                        case "getObjectAsBytes" -> {
                            assertEquals(S3ManualMeasurementStore.KEY, ((GetObjectRequest) args[0]).key());
                            if (deny) throw S3Exception.builder().statusCode(403).build();
                            return ResponseBytes.fromByteArray(GetObjectResponse.builder().eTag(eTag).build(), body.getBytes(StandardCharsets.UTF_8));
                        }
                        case "putObject" -> {
                            PutObjectRequest request = (PutObjectRequest) args[0];
                            assertEquals(S3ManualMeasurementStore.KEY, request.key());
                            if (body == null) assertEquals("*", request.ifNoneMatch());
                            else if (!eTag.equals(request.ifMatch())) throw S3Exception.builder().statusCode(412).build();
                            try (var in = ((RequestBody) args[1]).contentStreamProvider().newStream()) {
                                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                            }
                            eTag = "etag-" + ++writes;
                            return PutObjectResponse.builder().eTag(eTag).build();
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                });
            }
        }
        Fake fake = new Fake();
        var store = new S3ManualMeasurementStore(fake.client(), "synthetic-bucket");
        assertTrue(store.read().isEmpty());
        var file = java.nio.file.Files.createTempFile("manual-synthetic", ".csv");
        try {
            java.nio.file.Files.writeString(file, ManualMeasurements.HEADER + "\n15.08.2032;17:30;6,20");
            String[] args = {"import", file.toString()};
            var config = Map.of("MANUAL_WELL_ID", "TEST-A");
            assertEquals(0, ManualMeasurements.run(args, config, System.out, System.err, () -> store, Clock.systemUTC()));
            var initial = store.read().orElseThrow();
            assertEquals("etag-1", initial.eTag());
            assertEquals(0, ManualMeasurements.run(args, config, System.out, System.err, () -> store, Clock.systemUTC()));
            assertEquals(1, fake.writes);
            fake.deny = true;
            assertEquals("ACCESS_DENIED", assertThrows(WellException.class, store::read).code());
            fake.deny = false;
            java.nio.file.Files.writeString(file, ManualMeasurements.HEADER + "\n15.08.2032;18:30;6,20");
            assertEquals(0, ManualMeasurements.run(args, config, System.out, System.err, () -> store, Clock.systemUTC()));
            assertEquals(2, fake.writes);
            assertEquals("CONFLICT", assertThrows(WellException.class, () -> store.replace(initial.series(), initial.eTag())).code());
            assertEquals(2, store.read().orElseThrow().series().days().getFirst().revisions().size());
            assertEquals("CONFLICT", assertThrows(WellException.class, () -> store.create(initial.series())).code());
        } finally { java.nio.file.Files.deleteIfExists(file); }
    }
}
