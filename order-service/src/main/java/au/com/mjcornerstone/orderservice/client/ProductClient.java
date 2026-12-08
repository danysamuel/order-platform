package au.com.mjcornerstone.orderservice.client;

import au.com.mjcornerstone.orderservice.exception.ProductServiceException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
import java.time.Duration;
import java.util.function.Supplier;

@Component
public class ProductClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ProductClient(RestClient.Builder restClientBuilder,
                         @Value("${services.product.base-url}") String baseUrl,
                         CircuitBreaker productCircuitBreaker,
                         Retry productRetry) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        this.circuitBreaker = productCircuitBreaker;
        this.retry = productRetry;
    }

    public ReserveResponse reserve(ReserveRequest request, String authorizationHeader) {
        // Retry wraps the circuit breaker: each retry attempt is also counted by the breaker
        Supplier<ReserveResponse> call = () -> doReserve(request, authorizationHeader);
        Supplier<ReserveResponse> protectedCall =
                Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, call));
        try {
            return protectedCall.get();
        } catch (CallNotPermittedException e) {
            throw new ProductServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Product service is temporarily unavailable, please try again shortly");
        }
    }

    private ReserveResponse doReserve(ReserveRequest request, String authorizationHeader) {
        try {
            return restClient.post()
                    .uri("/api/products/reserve")
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .onStatus(s -> s.value() == 409, (req, res) -> {
                        throw new ProductServiceException(HttpStatus.CONFLICT, "Insufficient stock for one or more items");
                    })
                    .onStatus(s -> s.value() == 404, (req, res) -> {
                        throw new ProductServiceException(HttpStatus.UNPROCESSABLE_ENTITY, "One or more products do not exist");
                    })
                    .onStatus(s -> s.isError(), (req, res) -> {
                        throw new ProductServiceException(HttpStatus.BAD_GATEWAY, "Product service error: " + res.getStatusCode());
                    })
                    .body(ReserveResponse.class);
        } catch (ResourceAccessException e) {
            // Connection refused = request never reached product-service → safe to retry.
            // Read timeout = it may have reserved stock already → NOT safe to retry.
            boolean neverArrived = e.getCause() instanceof ConnectException;
            throw new ProductServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Product service is unavailable", neverArrived);
        }
    }
}