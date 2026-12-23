package at.grundwasser.well;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectVersionsRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * S3-backed versioned store using a fixed neutral object key and ETag conditional writes.
 */
public final class S3WellStore implements WellStore {
    static final String DEFAULT_KEY = "well/profile.json";

    private final S3Client s3;
    private final String bucket;
    private final String key;

    public S3WellStore(S3Client s3, String bucket) {
        this(s3, bucket, DEFAULT_KEY);
    }

    S3WellStore(S3Client s3, String bucket, String key) {
        if (bucket == null || bucket.isBlank()) throw new WellException("MISSING_BUCKET_CONFIGURATION");
        if (key == null || key.isBlank()) throw new WellException("MISSING_KEY_CONFIGURATION");
        this.s3 = s3;
        this.bucket = bucket.strip();
        this.key = key.strip();
    }

    String objectKey() {
        return key;
    }

    @Override
    public Optional<StoredWell> readCurrent() {
        return readInternal(null);
    }

    @Override
    public Optional<StoredWell> readVersion(String versionId) {
        if (versionId == null || versionId.isBlank()) throw new WellException("MISSING_VERSION_ID");
        return readInternal(versionId.strip());
    }

    private Optional<StoredWell> readInternal(String versionId) {
        try {
            var req = GetObjectRequest.builder().bucket(bucket).key(key);
            if (versionId != null) req.versionId(versionId);
            ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(req.build());
            GetObjectResponse resp = bytes.response();
            WellJson.WellRevision revision = WellJson.parseRevision(bytes.asString(StandardCharsets.UTF_8));
            return Optional.of(new StoredWell(resp.versionId(), resp.eTag(), revision));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404 && e.awsErrorDetails() != null
                    && "NoSuchVersion".equals(e.awsErrorDetails().errorCode())) return Optional.empty();
            if (versionId == null && e.statusCode() == 403) {
                try {
                    // Without unscoped ListBucket, S3 may return 403 for a missing object.
                    var objects = s3.listObjectsV2(r -> r.bucket(bucket).prefix(key));
                    if (!Boolean.TRUE.equals(objects.isTruncated())
                            && objects.contents().stream().noneMatch(o -> key.equals(o.key()))) {
                        return Optional.empty();
                    }
                } catch (RuntimeException ignored) {
                    throw new WellException("READ_FAILED");
                }
            }
            throw mapS3Exception("READ_FAILED", e);
        }
    }

    @Override
    public List<VersionInfo> listVersions() {
        try {
            var req = ListObjectVersionsRequest.builder().bucket(bucket).prefix(key).build();
            var resp = s3.listObjectVersions(req);
            return resp.versions().stream()
                    .filter(v -> key.equals(v.key()))
                    .map(v -> new VersionInfo(
                            v.versionId(),
                            v.lastModified(),
                            v.eTag(),
                            Boolean.TRUE.equals(v.isLatest())
                    ))
                    .toList();
        } catch (S3Exception e) {
            throw mapS3Exception("LIST_VERSIONS_FAILED", e);
        }
    }

    @Override
    public String writeIfAbsent(WellJson.WellRevision revision) {
        String body = WellJson.writeRevision(revision);
        try {
            var req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("application/json")
                    .ifNoneMatch("*")
                    .build();
            PutObjectResponse resp = s3.putObject(req, RequestBody.fromString(body, StandardCharsets.UTF_8));
            return resp.versionId();
        } catch (S3Exception e) {
            throw mapS3Exception("WRITE_FAILED", e);
        }
    }

    @Override
    public String writeIfMatch(WellJson.WellRevision revision, String expectedETag) {
        if (expectedETag == null || expectedETag.isBlank()) throw new WellException("MISSING_ETAG");
        String body = WellJson.writeRevision(revision);
        try {
            var req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("application/json")
                    .ifMatch(expectedETag)
                    .build();
            PutObjectResponse resp = s3.putObject(req, RequestBody.fromString(body, StandardCharsets.UTF_8));
            return resp.versionId();
        } catch (S3Exception e) {
            throw mapS3Exception("WRITE_FAILED", e);
        }
    }

    private static WellException mapS3Exception(String fallbackCode, S3Exception e) {
        int code = e.statusCode();
        if (code == 412 || code == 409) return new WellException("CONFLICT");
        if (code == 403 || code == 401) return new WellException("ACCESS_DENIED");
        return new WellException(fallbackCode);
    }
}
