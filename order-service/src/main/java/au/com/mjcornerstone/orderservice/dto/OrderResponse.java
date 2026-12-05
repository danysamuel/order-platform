package au.com.mjcornerstone.orderservice.dto;

import au.com.mjcornerstone.orderservice.entity.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, String status, BigDecimal totalAmount,
                            Instant createdAt, List<Item> items) {

    public record Item(Long productId, String productName, BigDecimal unitPrice,
                       Integer quantity, BigDecimal lineTotal) {}

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getStatus().name(), o.getTotalAmount(), o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new Item(i.getProductId(), i.getProductName(), i.getUnitPrice(),
                                i.getQuantity(), i.getLineTotal()))
                        .toList());
    }
}