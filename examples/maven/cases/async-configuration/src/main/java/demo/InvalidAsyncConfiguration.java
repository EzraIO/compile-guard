package demo;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;

@Configuration
final class InvalidAsyncConfiguration {
    @Async
    void warmUp() {
    }
}
