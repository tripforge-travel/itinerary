package travel.tripforge.itinerary.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DocumentDB connection extras. The URI (spring.data.mongodb.uri) carries no credentials;
 * the username and password come from the service's secret, the CA bundle from the platform.
 */
@ConfigurationProperties(prefix = "tripforge.mongo")
public record MongoProperties(String username, String password, String tlsCaFile, String authSource) {

    public MongoProperties {
        authSource = (authSource == null || authSource.isBlank()) ? "admin" : authSource;
    }

    public boolean hasCredentials() {
        return username != null && !username.isBlank();
    }

    public boolean hasTlsCaFile() {
        return tlsCaFile != null && !tlsCaFile.isBlank();
    }
}
