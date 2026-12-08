package au.com.mjcornerstone.orderservice.service;

import au.com.mjcornerstone.orderservice.entity.Order;
import au.com.mjcornerstone.orderservice.entity.OutboxEvent;
import au.com.mjcornerstone.orderservice.event.OrderPlacedEvent;
import au.com.mjcornerstone.orderservice.repository.OrderRepository;
import au.com.mjcornerstone.orderservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OrderPersistenceService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    @Transactional
    public Order saveWithEvent(Order order) {
        Order saved = orderRepository.saveAndFlush(order);
        OrderPlacedEvent event = new OrderPlacedEvent(
                saved.getId(), saved.getUserEmail(),
                saved.getTotalAmount(), saved.getCreatedAt());
        outboxEventRepository.save(OutboxEvent.builder()
                .topic("order-placed")
                .eventKey(saved.getId().toString())
                .payload(jsonMapper.writeValueAsString(event))
                .build());
        return saved;
    }
}