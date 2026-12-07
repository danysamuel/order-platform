package au.com.mjcornerstone.notificationservice.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderPlacedListener {

    @KafkaListener(topics = "order-placed")
    public void onOrderPlaced(OrderPlacedEvent event) {
        log.info("Sending confirmation email to {} for order {} (total {})",
                event.userEmail(), event.orderId(), event.totalAmount());
    }
}