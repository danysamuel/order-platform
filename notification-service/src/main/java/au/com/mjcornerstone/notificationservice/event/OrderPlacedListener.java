package au.com.mjcornerstone.notificationservice.event;

import au.com.mjcornerstone.notificationservice.entity.ProcessedEvent;
import au.com.mjcornerstone.notificationservice.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPlacedListener {

    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    @KafkaListener(topics = "order-placed")
    public void onOrderPlaced(OrderPlacedEvent event) {
        String key = "order-placed:" + event.orderId();
        if (processedEventRepository.existsById(key)) {
            log.info("Skipping duplicate event for order {}", event.orderId());
            return;
        }
        log.info("Sending confirmation email to {} for order {} (total {})",
                event.userEmail(), event.orderId(), event.totalAmount());
        processedEventRepository.save(new ProcessedEvent(key, Instant.now()));
    }
}