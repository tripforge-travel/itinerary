package travel.tripforge.itinerary.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongodb.MongoClientSettings;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MongoClientConfigTest {

    @Test
    void appliesCredentialsAndCaBundle() throws URISyntaxException {
        String ca = Path.of(getClass().getResource("/test-ca.pem").toURI()).toString();
        MongoClientSettings.Builder builder = MongoClientSettings.builder();

        new MongoClientConfig().tripforgeMongoCustomizer(new MongoProperties("app", "secret", ca, null))
                .customize(builder);
        MongoClientSettings settings = builder.build();

        assertThat(settings.getCredential().getUserName()).isEqualTo("app");
        assertThat(settings.getCredential().getSource()).isEqualTo("admin");
        assertThat(settings.getSslSettings().isEnabled()).isTrue();
        assertThat(settings.getSslSettings().getContext()).isNotNull();
    }

    @Test
    void leavesLocalDefaultsAlone() {
        MongoClientSettings.Builder builder = MongoClientSettings.builder();

        new MongoClientConfig().tripforgeMongoCustomizer(new MongoProperties("", "", "", null)).customize(builder);

        assertThat(builder.build().getCredential()).isNull();
        assertThat(builder.build().getSslSettings().isEnabled()).isFalse();
    }

    @Test
    void failsClearlyOnAMissingCaBundle() {
        assertThatThrownBy(() -> MongoClientConfig.sslContext(Path.of("/does/not/exist.pem")))
                .hasMessageContaining("/does/not/exist.pem");
    }
}
