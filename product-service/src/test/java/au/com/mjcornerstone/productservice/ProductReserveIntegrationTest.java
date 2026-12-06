package au.com.mjcornerstone.productservice;

import au.com.mjcornerstone.productservice.dto.ReserveRequest;
import au.com.mjcornerstone.productservice.entity.Product;
import au.com.mjcornerstone.productservice.exception.InsufficientStockException;
import au.com.mjcornerstone.productservice.repository.ProductRepository;
import au.com.mjcornerstone.productservice.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=")
class ProductReserveIntegrationTest {

    @Autowired
    ProductService service;

    @Autowired
    ProductRepository repository;

    Long keyboardId;
    Long mouseId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        keyboardId = repository.save(Product.builder()
                .name("Keyboard").price(new BigDecimal("109.99")).stock(5).build()).getId();
        mouseId = repository.save(Product.builder()
                .name("Mouse").price(new BigDecimal("49.50")).stock(10).build()).getId();
    }

    @Test
    void reserve_reducesStockInDatabase() {
        service.reserve(new ReserveRequest(List.of(
                new ReserveRequest.Item(keyboardId, 2),
                new ReserveRequest.Item(mouseId, 3))));

        assertThat(repository.findById(keyboardId).orElseThrow().getStock()).isEqualTo(3);
        assertThat(repository.findById(mouseId).orElseThrow().getStock()).isEqualTo(7);
    }

    @Test
    void reserve_whenOneItemFails_rollsBackAllItems() {
        assertThatThrownBy(() -> service.reserve(new ReserveRequest(List.of(
                new ReserveRequest.Item(mouseId, 1),
                new ReserveRequest.Item(keyboardId, 999)))))
                .isInstanceOf(InsufficientStockException.class);

        // The mouse line succeeded first, but the whole transaction rolled back
        assertThat(repository.findById(mouseId).orElseThrow().getStock()).isEqualTo(10);
        assertThat(repository.findById(keyboardId).orElseThrow().getStock()).isEqualTo(5);
    }
}