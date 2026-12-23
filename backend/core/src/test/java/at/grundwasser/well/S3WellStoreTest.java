package at.grundwasser.well;

import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import static org.junit.jupiter.api.Assertions.*;

class S3WellStoreTest {

    private static final class FakeS3State {
        final List<String> seenKeys = new ArrayList<>();
        String currentBody;
        String currentETag;
        String currentVersionId;
        String v1Body;
    }

    private static S3Client fakeClient(FakeS3State state) {
        return (S3Client) Proxy.newProxyInstance(
                S3Client.class.getClassLoader(),
                new Class<?>[]{S3Client.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getObjectAsBytes" -> {
                            GetObjectRequest req = (GetObjectRequest) args[0];
                            state.seenKeys.add(req.key());
                            if ("v1".equals(req.versionId())) {
                                var resp = GetObjectResponse.builder().versionId("v1").eTag("\"e1\"").build();
                                return ResponseBytes.fromByteArray(resp, state.v1Body.getBytes(StandardCharsets.UTF_8));
                            }
                            if (state.currentBody == null) {
                                throw NoSuchKeyException.builder().message("missing").statusCode(404).build();
                            }
                            var resp = GetObjectResponse.builder()
                                    .versionId(state.currentVersionId)
                                    .eTag(state.currentETag)
                                    .build();
                            return ResponseBytes.fromByteArray(resp, state.currentBody.getBytes(StandardCharsets.UTF_8));
                        }
                        case "putObject" -> {
                            PutObjectRequest req = (PutObjectRequest) args[0];
                            RequestBody body = (RequestBody) args[1];
                            state.seenKeys.add(req.key());
                            if ("*".equals(req.ifNoneMatch()) && state.currentBody != null) {
                                throw S3Exception.builder().statusCode(412).message("PreconditionFailed").build();
                            }
                            if (req.ifMatch() != null && !req.ifMatch().equals(state.currentETag)) {
                                throw S3Exception.builder().statusCode(412).message("PreconditionFailed").build();
                            }
                            try (var in = body.contentStreamProvider().newStream()) {
                                String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                                if (state.v1Body == null) state.v1Body = content;
                                state.currentBody = content;
                                state.currentVersionId = state.currentVersionId == null ? "v1" : "v2";
                                state.currentETag = state.currentVersionId.equals("v1") ? "\"e1\"" : "\"e2\"";
                                return PutObjectResponse.builder()
                                        .versionId(state.currentVersionId)
                                        .eTag(state.currentETag)
                                        .build();
                            }
                        }
                        case "close" -> {
                            return null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    @Test
    void distinguishesMissingProfileFromDeniedReadAndMissingBucket() {
        for (boolean exists : new boolean[]{true, false}) {
            S3Client client = (S3Client) Proxy.newProxyInstance(S3Client.class.getClassLoader(),
                    new Class<?>[]{S3Client.class}, (proxy, method, args) -> {
                        if ("getObjectAsBytes".equals(method.getName())) {
                            throw S3Exception.builder().statusCode(403).build();
                        }
                        if ("listObjectsV2".equals(method.getName())) {
                            return ListObjectsV2Response.builder().isTruncated(false)
                                    .contents(exists ? List.of(S3Object.builder().key(S3WellStore.DEFAULT_KEY).build()) : List.of())
                                    .build();
                        }
                        throw new UnsupportedOperationException();
                    });
            var store = new S3WellStore(client, "test-well-bucket");
            if (exists) assertEquals("ACCESS_DENIED", assertThrows(WellException.class, store::readCurrent).code());
            else assertTrue(store.readCurrent().isEmpty());
        }
        S3Client missingBucket = (S3Client) Proxy.newProxyInstance(S3Client.class.getClassLoader(),
                new Class<?>[]{S3Client.class}, (proxy, method, args) -> {
                    throw S3Exception.builder().statusCode(404).build();
                });
        assertEquals("READ_FAILED", assertThrows(WellException.class,
                () -> new S3WellStore(missingBucket, "test-well-bucket").readCurrent()).code());
    }

    @Test
    void readsCurrentAndSpecificVersionWithNeutralKeyAndETag() throws Exception {
        var state = new FakeS3State();
        var store = new S3WellStore(fakeClient(state), "test-well-bucket");
        assertEquals("well/profile.json", store.objectKey());
        assertTrue(store.readCurrent().isEmpty());

        WellProfile profile = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(0));
        var rev1 = new WellJson.WellRevision("rev-1", Instant.parse("2026-12-22T06:00:00Z"), profile);
        String v1 = store.writeIfAbsent(rev1);
        assertEquals("v1", v1);

        var cur = store.readCurrent().orElseThrow();
        assertEquals("v1", cur.versionId());
        assertEquals("\"e1\"", cur.eTag());
        assertEquals("rev-1", cur.revision().revisionId());

        var rev2 = new WellJson.WellRevision("rev-2", Instant.parse("2026-12-22T07:00:00Z"), profile);
        String v2 = store.writeIfMatch(rev2, cur.eTag());
        assertEquals("v2", v2);

        var old = store.readVersion("v1").orElseThrow();
        assertEquals("rev-1", old.revision().revisionId());
        assertTrue(state.seenKeys.stream().allMatch("well/profile.json"::equals));
    }

    @Test
    void conditionalWritesPreventBlindOverwriteOnConflict() throws Exception {
        var state = new FakeS3State();
        var store = new S3WellStore(fakeClient(state), "test-well-bucket");
        WellProfile profile = WellJson.parseProfile(WellDataModelTest.syntheticProfiles().get(0));

        var rev1 = new WellJson.WellRevision("rev-1", Instant.parse("2026-12-22T06:00:00Z"), profile);
        store.writeIfAbsent(rev1);

        // Second writeIfAbsent conflicts
        assertEquals("CONFLICT", assertThrows(WellException.class, () -> store.writeIfAbsent(rev1)).getMessage());

        // Stale ETag writeIfMatch conflicts without overwriting
        String staleETag = "\"e1\"";
        var rev2 = new WellJson.WellRevision("rev-2", Instant.parse("2026-12-22T07:00:00Z"), profile);
        store.writeIfMatch(rev2, staleETag);

        var rev3 = new WellJson.WellRevision("rev-3", Instant.parse("2026-12-22T08:00:00Z"), profile);
        assertEquals("CONFLICT", assertThrows(WellException.class, () -> store.writeIfMatch(rev3, staleETag)).getMessage());
        assertEquals("rev-2", store.readCurrent().orElseThrow().revision().revisionId());
    }
}
