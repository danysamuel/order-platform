package au.com.mjcornerstone.orderservice.controller;

import au.com.mjcornerstone.orderservice.dto.CreateOrderRequest;
import au.com.mjcornerstone.orderservice.dto.OrderResponse;
import au.com.mjcornerstone.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> place(@AuthenticationPrincipal String email,
                                               @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
                                               @Valid @RequestBody CreateOrderRequest req) {
        OrderResponse created = orderService.placeOrder(email, req, authHeader);
        return ResponseEntity.created(URI.create("/api/orders/" + created.id())).body(created);
    }

    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal String email) {
        return orderService.myOrders(email);
    }

    @GetMapping("/{id}")
    public OrderResponse getMyOrder(@AuthenticationPrincipal String email, @PathVariable Long id) {
        return orderService.getMyOrder(id, email);
    }
}