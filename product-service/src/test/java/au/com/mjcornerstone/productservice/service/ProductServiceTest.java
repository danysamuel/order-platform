package au.com.mjcornerstone.productservice.service;

import au.com.mjcornerstone.productservice.dto.ReserveRequest;
import au.com.mjcornerstone.productservice.entity.Product;
import au.com.mjcornerstone.productservice.exception.InsufficientStockException;
import au.com.mjcornerstone.productservice.exception.ProductNotFoundException;
import au.com.mjcornerstone.productservice.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    ProductRepository repository;

    @InjectMocks
    ProductService service;

    private Product product(long id, String name, String price) {
        return Product.builder().id(id).name(name).price(new BigDecimal(price)).stock(10).build();
    }

    @Test
    void reserve_returnsConfirmedNameAndPrice() {
        when(repository.decrementStock(eq(1L), eq(2), any())).thenReturn(1);
        when(repository.findById(1L)).thenReturn(Optional.of(product(1, "Keyboard", "109.99")));

        var result = service.reserve(new ReserveRequest(List.of(new ReserveRequest.Item(1L, 2))));

        assertThat(result.items()).hasSize(1);
        var item = result.items().get(0);
        assertThat(item.name()).isEqualTo("Keyboard");
        assertThat(item.unitPrice()).isEqualByComparingTo("109.99");
        assertThat(item.quantity()).isEqualTo(2);
    }

    @Test
    void reserve_whenNotEnoughStock_throwsInsufficientStock() {
        when(repository.decrementStock(eq(1L), eq(999), any())).thenReturn(0);
        when(repository.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.reserve(
                new ReserveRequest(List.of(new ReserveRequest.Item(1L, 999)))))
                .isInstanceOf(InsufficientStockException.class);

        verify(repository, never()).findById(anyLong());
    }

    @Test
    void reserve_whenProductMissing_throwsNotFound() {
        when(repository.decrementStock(eq(42L), anyInt(), any())).thenReturn(0);
        when(repository.existsById(42L)).thenReturn(false);

        assertThatThrownBy(() -> service.reserve(
                new ReserveRequest(List.of(new ReserveRequest.Item(42L, 1)))))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void reserve_mergesDuplicateProductLines() {
        when(repository.decrementStock(eq(1L), eq(5), any())).thenReturn(1);
        when(repository.findById(1L)).thenReturn(Optional.of(product(1, "Keyboard", "109.99")));

        service.reserve(new ReserveRequest(List.of(
                new ReserveRequest.Item(1L, 2),
                new ReserveRequest.Item(1L, 3))));

        verify(repository).decrementStock(eq(1L), eq(5), any());
    }
}