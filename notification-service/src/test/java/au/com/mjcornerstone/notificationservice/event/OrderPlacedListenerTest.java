package au.com.mjcornerstone.notificationservice.event;

import au.com.mjcornerstone.notificationservice.entity.ProcessedEvent;
import au.com.mjcornerstone.notificationservice.repository.ProcessedEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderPlacedListenerTest {

    @Mock ProcessedEventRepository repository;
    @InjectMocks OrderPlacedListener listener;

    private final OrderPlacedEvent event =
            new OrderPlacedEvent(42L, "a@test.com", new BigDecimal("10.00"), Instant.now());

    @Test
    void processesNewEventAndRecordsIt() {
        when(repository.existsById("order-placed:42")).thenReturn(false);

        listener.onOrderPlaced(event);

        verify(repository).save(any(ProcessedEvent.class));
    }

    @Test
    void skipsDuplicateEvent() {
        when(repository.existsById("order-placed:42")).thenReturn(true);

        listener.onOrderPlaced(event);

        verify(repository, never()).save(any());
    }
}