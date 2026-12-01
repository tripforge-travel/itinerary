package travel.tripforge.itinerary.config;

import com.mongodb.MongoCredential;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds the secret credentials and the AWS CA bundle to the auto-configured MongoClient. */
@Configuration(proxyBeanMethods = false)
public class MongoClientConfig {

    @Bean
    MongoClientSettingsBuilderCustomizer tripforgeMongoCustomizer(MongoProperties props) {
        return builder -> {
            if (props.hasCredentials()) {
                builder.credential(MongoCredential.createCredential(
                        props.username(), props.authSource(), props.password().toCharArray()));
            }
            if (props.hasTlsCaFile()) {
                SSLContext context = sslContext(Path.of(props.tlsCaFile()));
                builder.applyToSslSettings(ssl -> ssl.enabled(true).context(context));
            }
        };
    }

    static SSLContext sslContext(Path caBundle) {
        try (InputStream in = Files.newInputStream(caBundle)) {
            KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
            trustStore.load(null, null);
            int i = 0;
            for (Certificate cert : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
                trustStore.setCertificateEntry("ca-" + i++, cert);
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(trustStore);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, tmf.getTrustManagers(), null);
            return context;
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("Cannot load the DocumentDB CA bundle from " + caBundle, e);
        }
    }
}
