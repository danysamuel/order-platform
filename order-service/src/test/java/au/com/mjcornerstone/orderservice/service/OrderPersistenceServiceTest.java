package au.com.mjcornerstone.orderservice.service;

import au.com.mjcornerstone.orderservice.TestcontainersConfiguration;
import au.com.mjcornerstone.orderservice.entity.Order;
import au.com.mjcornerstone.orderservice.entity.OrderStatus;
import au.com.mjcornerstone.orderservice.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=",
        "spring.task.scheduling.enabled=false"
})
class OrderPersistenceServiceTest {

    @Autowired OrderPersistenceService service;
    @Autowired OutboxEventRepository outboxRepository;

    @Test
    void savesOrderAndOutboxEventTogether() {
        Order order = Order.builder()
                .userEmail("test@test.com")
                .status(OrderStatus.CONFIRMED)
                .totalAmount(new BigDecimal("10.00"))
                .build();

        Order saved = service.saveWithEvent(order);

        assertThat(saved.getId()).isNotNull();
        var events = outboxRepository.findTop100BySentAtIsNullOrderByIdAsc();
        assertThat(events)
                .anySatisfy(e -> {
                    assertThat(e.getEventKey()).isEqualTo(saved.getId().toString());
                    assertThat(e.getTopic()).isEqualTo("order-placed");
                    assertThat(e.getPayload()).contains("test@test.com");
                });
    }
}