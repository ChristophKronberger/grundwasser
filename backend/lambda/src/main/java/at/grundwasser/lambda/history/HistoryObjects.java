package at.grundwasser.lambda.history;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.core.sync.RequestBody;

record HistoryObjects(S3Client s3, String bucket) {
    HistoryImport.FileData read(HistoryImport.Input input) {
        var file = s3.getObjectAsBytes(r -> r.bucket(bucket).key(input.key()).versionId(input.version()));
        return new HistoryImport.FileData(file.asByteArray(), file.response().metadata().get("retrieved-at"));
    }

    boolean finished(String key) {
        return s3.listObjectsV2(r -> r.bucket(bucket).prefix(key).maxKeys(1))
                .contents().stream().anyMatch(obj -> key.equals(obj.key()));
    }

    void put(String key, byte[] bytes) {
        try {
            s3.putObject(r -> r.bucket(bucket).key(key).ifNoneMatch("*"), RequestBody.fromBytes(bytes));
        } catch (S3Exception e) {
            if (e.statusCode() != 412) throw e;
        }
    }
}
