package au.com.mjcornerstone.notificationservice.event;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderPlacedEvent(Long orderId, String userEmail, BigDecimal totalAmount, Instant createdAt) {}