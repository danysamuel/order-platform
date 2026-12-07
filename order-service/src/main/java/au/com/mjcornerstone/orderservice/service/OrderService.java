package au.com.mjcornerstone.orderservice.service;

import au.com.mjcornerstone.orderservice.client.ProductClient;
import au.com.mjcornerstone.orderservice.client.ReserveRequest;
import au.com.mjcornerstone.orderservice.client.ReserveResponse;
import au.com.mjcornerstone.orderservice.dto.CreateOrderRequest;
import au.com.mjcornerstone.orderservice.dto.OrderResponse;
import au.com.mjcornerstone.orderservice.entity.Order;
import au.com.mjcornerstone.orderservice.entity.OrderItem;
import au.com.mjcornerstone.orderservice.entity.OrderStatus;
import au.com.mjcornerstone.orderservice.event.OrderEventPublisher;
import au.com.mjcornerstone.orderservice.event.OrderPlacedEvent;
import au.com.mjcornerstone.orderservice.exception.OrderNotFoundException;
import au.com.mjcornerstone.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final OrderEventPublisher orderEventPublisher;

    public OrderResponse placeOrder(String userEmail, CreateOrderRequest req, String authHeader) {
        // 1. Reserve stock and get trusted prices from product-service (remote call, no DB transaction open)
        ReserveRequest reserveRequest = new ReserveRequest(req.items().stream()
                .map(i -> new ReserveRequest.Item(i.productId(), i.quantity()))
                .toList());
        ReserveResponse reserved = productClient.reserve(reserveRequest, authHeader);

        // 2. Build the order from the confirmed data
        Order order = Order.builder()
                .userEmail(userEmail)
                .status(OrderStatus.CONFIRMED)
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (ReserveResponse.ReservedItem r : reserved.items()) {
            BigDecimal lineTotal = r.unitPrice().multiply(BigDecimal.valueOf(r.quantity()));
            order.addItem(OrderItem.builder()
                    .productId(r.productId())
                    .productName(r.name())
                    .unitPrice(r.unitPrice())
                    .quantity(r.quantity())
                    .lineTotal(lineTotal)
                    .build());
            total = total.add(lineTotal);
        }
        order.setTotalAmount(total);

        // 3. Save (save() runs in its own transaction and commits here)
        Order saved = orderRepository.save(order);

        // 4. Announce it — only after the order is safely committed
        orderEventPublisher.publish(new OrderPlacedEvent(
                saved.getId(),
                saved.getUserEmail(),
                saved.getTotalAmount(),
                saved.getCreatedAt()));

        return OrderResponse.from(saved);
    }


    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(String userEmail) {
        return orderRepository.findByUserEmailOrderByCreatedAtDesc(userEmail).stream()
                .map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Long id, String userEmail) {
        return orderRepository.findByIdAndUserEmail(id, userEmail)
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
