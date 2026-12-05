package au.com.mjcornerstone.orderservice.client;

import java.util.List;

public record ReserveRequest(List<Item> items) {
    public record Item(Long productId, Integer quantity) {}
}