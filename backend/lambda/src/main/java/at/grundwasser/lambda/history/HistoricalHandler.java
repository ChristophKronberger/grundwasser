package at.grundwasser.lambda.history;

import at.grundwasser.importer.Observation;
import com.amazonaws.services.lambda.runtime.*;
import java.io.*;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@jakarta.inject.Named("historical-import")
public final class HistoricalHandler implements RequestStreamHandler {
    record Storage(HistoryObjects objects, MonthStore months) implements HistoryImport.Store {
        public HistoryImport.FileData read(HistoryImport.Input input) { return objects.read(input); }
        public boolean finished(String key) { return objects.finished(key); }
        public void put(String key, byte[] bytes) { objects.put(key, bytes); }
        public String write(Observation row, String hash, String manifest) {
            return months.write(row, hash, manifest);
        }
    }

    @Override public void handleRequest(InputStream input, OutputStream output, Context context) throws IOException {
        try (var http = UrlConnectionHttpClient.create();
             var ssm = SsmClient.builder().httpClient(http).build();
             var s3 = S3Client.builder().httpClient(http).build();
             var db = DynamoDbClient.builder().httpClient(http).build()) {
            String bucket = System.getenv("HISTORY_BUCKET");
            var storage = new Storage(new HistoryObjects(s3,bucket),
                    new MonthStore(System.getenv("SERIES_TABLE"),db::putItem));
            new HistoryImport(bucket,HistoryImport.selection(ssm),storage).process(HistoryImport.JSON.readTree(input));
        } catch (Exception ignored) {
            throw new IOException("HISTORY_IMPORT_FAILED");
        }
    }
}
