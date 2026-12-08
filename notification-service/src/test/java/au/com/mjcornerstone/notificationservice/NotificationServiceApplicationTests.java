package au.com.mjcornerstone.notificationservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class NotificationServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}