package au.com.mjcornerstone.productservice.repository;

import au.com.mjcornerstone.productservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}