package au.com.mjcornerstone.orderservice.client;

import java.math.BigDecimal;
import java.util.List;

public record ReserveResponse(List<ReservedItem> items) {
    public record ReservedItem(Long productId, String name, BigDecimal unitPrice, int quantity) {}
}