package au.com.mjcornerstone.orderservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ProductServiceException extends RuntimeException {

    private final HttpStatus status;
    private final boolean retryable;

    public ProductServiceException(HttpStatus status, String message) {
        this(status, message, false);
    }

    public ProductServiceException(HttpStatus status, String message, boolean retryable) {
        super(message);
        this.status = status;
        this.retryable = retryable;
    }

    /** Infrastructure problem (5xx) — counts against the circuit breaker. 4xx business errors don't. */
    public boolean isServiceFailure() {
        return status.is5xxServerError();
    }
}