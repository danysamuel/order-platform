package au.com.mjcornerstone.productservice.dto;

import au.com.mjcornerstone.productservice.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(Long id, String name, String description,
                              BigDecimal price, Integer stock, Instant updatedAt) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(),
                p.getPrice(), p.getStock(), p.getUpdatedAt());
    }
}