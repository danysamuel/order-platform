package au.com.mjcornerstone.orderservice.repository;

import au.com.mjcornerstone.orderservice.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findTop100BySentAtIsNullOrderByIdAsc();
}