package au.com.mjcornerstone.orderservice.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class OtelLoggingConfig {

    @Bean
    InitializingBean installOtelAppender(OpenTelemetry openTelemetry) {
        return () -> {
            OpenTelemetryAppender.install(openTelemetry);
            log.info("OpenTelemetry log appender installed with {}", openTelemetry.getClass().getSimpleName());
        };
    }
}