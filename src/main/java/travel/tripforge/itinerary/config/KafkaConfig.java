package travel.tripforge.itinerary.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * A booking event that cannot be applied (DocumentDB unavailable, say) is tried again every 5 seconds until it
 * goes through, so "My trips" never misses a booking; later events of the same booking wait behind it.
 */
@Configuration(proxyBeanMethods = false)
public class KafkaConfig {

    @Bean
    DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(5_000L, FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}
