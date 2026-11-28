package in.tribaleduai.api.shared.storage;

import in.tribaleduai.api.shared.config.AppProperties;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

/**
 * S3-compatible private object storage (R§3.3). Locally backed by RustFS; any S3-compatible
 * store can be substituted through configuration. Buckets are never public (R§8.7).
 */
@Configuration
public class ObjectStorageConfig {

    private static final Logger log = LoggerFactory.getLogger(ObjectStorageConfig.class);

    @Bean(destroyMethod = "close")
    S3Client s3Client(AppProperties props) {
        var os = props.objectStorage();
        return S3Client.builder()
                .endpointOverride(URI.create(os.endpoint()))
                .region(Region.of(os.region()))
                .forcePathStyle(true)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(os.accessKey(), os.secretKey())))
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    /** Creates the private bucket on startup in local/dev. Never fails startup: health reports storage state. */
    @Bean
    ApplicationRunner objectStorageBootstrap(S3Client s3, AppProperties props) {
        return args -> {
            var os = props.objectStorage();
            if (!os.createBucketOnStartup()) {
                return;
            }
            try {
                s3.headBucket(b -> b.bucket(os.bucket()));
            } catch (NoSuchBucketException e) {
                s3.createBucket(b -> b.bucket(os.bucket()));
                log.info("Created private object-storage bucket '{}'", os.bucket());
            } catch (RuntimeException e) {
                log.warn("Object storage not reachable at startup; bucket check skipped ({})", e.getClass().getSimpleName());
            }
        };
    }
}
