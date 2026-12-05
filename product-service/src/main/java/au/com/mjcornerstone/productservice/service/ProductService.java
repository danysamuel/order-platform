package au.com.mjcornerstone.productservice.service;

import au.com.mjcornerstone.productservice.dto.PageResponse;
import au.com.mjcornerstone.productservice.dto.ProductRequest;
import au.com.mjcornerstone.productservice.dto.ProductResponse;
import au.com.mjcornerstone.productservice.dto.ReserveRequest;
import au.com.mjcornerstone.productservice.dto.ReserveResponse;
import au.com.mjcornerstone.productservice.entity.Product;
import au.com.mjcornerstone.productservice.exception.InsufficientStockException;
import au.com.mjcornerstone.productservice.exception.ProductNotFoundException;
import au.com.mjcornerstone.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository repository;

    @Transactional
    public ProductResponse create(ProductRequest req) {
        Product p = Product.builder()
                .name(req.name())
                .description(req.description())
                .price(req.price())
                .stock(req.stock())
                .build();
        return ProductResponse.from(repository.save(p));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return ProductResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(Pageable pageable) {
        return PageResponse.from(repository.findAll(pageable).map(ProductResponse::from));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest req) {
        Product p = find(id);
        p.setName(req.name());
        p.setDescription(req.description());
        p.setPrice(req.price());
        p.setStock(req.stock());
        return ProductResponse.from(repository.saveAndFlush(p));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    @Transactional
    public ReserveResponse reserve(ReserveRequest req) {
        // Merge duplicate product lines and sort by id (consistent lock order avoids deadlocks)
        Map<Long, Integer> wanted = req.items().stream()
                .collect(Collectors.toMap(ReserveRequest.Item::productId,
                        ReserveRequest.Item::quantity, Integer::sum, TreeMap::new));

        List<ReserveResponse.ReservedItem> reserved = new ArrayList<>();
        Instant now = Instant.now();

        for (var entry : wanted.entrySet()) {
            Long id = entry.getKey();
            int qty = entry.getValue();
            if (repository.decrementStock(id, qty, now) == 0) {
                if (!repository.existsById(id)) throw new ProductNotFoundException(id);
                throw new InsufficientStockException(id);
            }
            Product p = find(id);
            reserved.add(new ReserveResponse.ReservedItem(p.getId(), p.getName(), p.getPrice(), qty));
        }
        return new ReserveResponse(reserved);
    }

    private Product find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}