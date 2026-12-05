package au.com.mjcornerstone.orderservice.client;

import au.com.mjcornerstone.orderservice.exception.ProductServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import java.time.Duration;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(@Value("${services.product.base-url}") String baseUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public ReserveResponse reserve(ReserveRequest request, String authorizationHeader) {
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
            throw new ProductServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Product service is unavailable");
        }
    }
}