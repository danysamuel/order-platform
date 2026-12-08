package au.com.mjcornerstone.orderservice.event;

import au.com.mjcornerstone.orderservice.entity.OutboxEvent;
import au.com.mjcornerstone.orderservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 1000)
    public void relay() {
        for (OutboxEvent e : outboxEventRepository.findTop100BySentAtIsNullOrderByIdAsc()) {
            try {
                kafkaTemplate.send(e.getTopic(), e.getEventKey(), e.getPayload())
                        .get(5, TimeUnit.SECONDS);
                e.setSentAt(Instant.now());
                outboxEventRepository.save(e);
                log.info("Relayed outbox event {} for order {}", e.getId(), e.getEventKey());
            } catch (Exception ex) {
                log.warn("Kafka unavailable, will retry outbox event {}", e.getId());
                return;
            }
        }
    }
}