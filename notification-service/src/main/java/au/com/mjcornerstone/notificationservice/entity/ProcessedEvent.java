package au.com.mjcornerstone.notificationservice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "processed_events")
@Getter @NoArgsConstructor @AllArgsConstructor
public class ProcessedEvent {
    @Id
    private String eventKey;
    private Instant processedAt;
}