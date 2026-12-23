package at.grundwasser.measurements;

import at.grundwasser.well.WellException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public final class S3ManualMeasurementStore implements ManualMeasurements.Store {
    static final String KEY = "measurements/daily.json";
    private final S3Client s3;
    private final String bucket;

    public S3ManualMeasurementStore(S3Client s3, String bucket) {
        if (bucket == null || bucket.isBlank()) throw new WellException("MISSING_BUCKET_CONFIGURATION");
        this.s3 = s3;
        this.bucket = bucket;
    }

    public Optional<ManualMeasurements.Stored> read() {
        try {
            // Prefix-limited listing distinguishes missing data from denied object access.
            var listing = s3.listObjectsV2(ListObjectsV2Request.builder().bucket(bucket).prefix(KEY).build());
            if (listing.contents().stream().noneMatch(object -> KEY.equals(object.key()))) return Optional.empty();
            var bytes = s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(KEY).build());
            String eTag = bytes.response().eTag();
            if (eTag == null || eTag.isBlank()) throw new WellException("MISSING_ETAG");
            return Optional.of(new ManualMeasurements.Stored(ManualMeasurements.parseJson(bytes.asString(StandardCharsets.UTF_8)), eTag));
        } catch (S3Exception e) {
            throw mapError(e, "READ_FAILED");
        }
    }

    public void create(ManualMeasurements.Series series) {
        write(series, request().ifNoneMatch("*").build());
    }

    public void replace(ManualMeasurements.Series series, String expectedETag) {
        if (expectedETag == null || expectedETag.isBlank()) throw new WellException("MISSING_ETAG");
        write(series, request().ifMatch(expectedETag).build());
    }

    private PutObjectRequest.Builder request() {
        return PutObjectRequest.builder().bucket(bucket).key(KEY).contentType("application/json");
    }

    private void write(ManualMeasurements.Series series, PutObjectRequest request) {
        try {
            s3.putObject(request, RequestBody.fromString(ManualMeasurements.json(series), StandardCharsets.UTF_8));
        } catch (S3Exception e) {
            throw mapError(e, "WRITE_FAILED");
        }
    }

    private static WellException mapError(S3Exception e, String fallback) {
        return switch (e.statusCode()) {
            case 401, 403 -> new WellException("ACCESS_DENIED");
            case 409, 412 -> new WellException("CONFLICT");
            default -> new WellException(fallback);
        };
    }
}
