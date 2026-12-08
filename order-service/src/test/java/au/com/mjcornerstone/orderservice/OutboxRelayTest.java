package au.com.mjcornerstone.orderservice;

import au.com.mjcornerstone.orderservice.entity.OutboxEvent;
import au.com.mjcornerstone.orderservice.event.OutboxRelay;
import au.com.mjcornerstone.orderservice.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock OutboxEventRepository repository;
    @Mock KafkaTemplate<String, String> kafkaTemplate;
    @InjectMocks
    OutboxRelay relay;

    private OutboxEvent event() {
        return OutboxEvent.builder().id(1L).topic("order-placed")
                .eventKey("42").payload("{}").build();
    }

    @Test
    void marksEventSentWhenKafkaAcknowledges() {
        OutboxEvent e = event();
        when(repository.findTop100BySentAtIsNullOrderByIdAsc()).thenReturn(List.of(e));
        when(kafkaTemplate.send("order-placed", "42", "{}"))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        relay.relay();

        assertThat(e.getSentAt()).isNotNull();
        verify(repository).save(e);
    }

    @Test
    void leavesEventUnsentWhenKafkaFails() {
        OutboxEvent e = event();
        when(repository.findTop100BySentAtIsNullOrderByIdAsc()).thenReturn(List.of(e));
        when(kafkaTemplate.send("order-placed", "42", "{}"))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka down")));

        relay.relay();

        assertThat(e.getSentAt()).isNull();
        verify(repository, never()).save(any());
    }
}