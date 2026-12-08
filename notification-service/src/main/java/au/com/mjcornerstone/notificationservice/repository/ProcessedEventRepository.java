package au.com.mjcornerstone.notificationservice.repository;

import au.com.mjcornerstone.notificationservice.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {}