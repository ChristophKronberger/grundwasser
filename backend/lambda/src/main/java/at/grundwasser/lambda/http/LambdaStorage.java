package at.grundwasser.lambda.http;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

/** Create the client on first use, never at native image build time. */
final class LambdaStorage {
    private static S3Client client;

    private LambdaStorage() {}

    static synchronized S3Client s3Client() {
        if (client == null) {
            client = S3Client.builder().httpClientBuilder(UrlConnectionHttpClient.builder()).build();
        }
        return client;
    }
}
