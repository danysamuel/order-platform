package au.com.mjcornerstone.orderservice.config;

import au.com.mjcornerstone.orderservice.exception.ProductServiceException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Slf4j
@Configuration
public class ResilienceConfig {

    @Bean
    public CircuitBreaker productCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)                       // look at the last 10 calls
                .minimumNumberOfCalls(5)                     // need at least 5 before judging
                .failureRateThreshold(50)                    // open if 50%+ failed
                .waitDurationInOpenState(Duration.ofSeconds(15))
                .permittedNumberOfCallsInHalfOpenState(2)    // test calls after the wait
                .recordException(e -> e instanceof ProductServiceException p && p.isServiceFailure())
                .build();

        CircuitBreaker cb = CircuitBreaker.of("productService", config);
        cb.getEventPublisher().onStateTransition(e ->
                log.warn("Product service circuit breaker: {}", e.getStateTransition()));
        return cb;
    }

    @Bean
    public Retry productRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)                                              // 1 call + 2 retries
                .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofMillis(200), 2))
                .retryOnException(e -> e instanceof ProductServiceException p && p.isRetryable())
                .build();

        Retry retry = Retry.of("productService", config);
        retry.getEventPublisher().onRetry(e ->
                log.info("Retrying product-service call, attempt {}", e.getNumberOfRetryAttempts()));
        return retry;
    }
}