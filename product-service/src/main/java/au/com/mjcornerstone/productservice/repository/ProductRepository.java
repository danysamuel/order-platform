package au.com.mjcornerstone.productservice.repository;

import au.com.mjcornerstone.productservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Modifying
    @Query("""
           update Product p
              set p.stock = p.stock - :qty, p.updatedAt = :now
            where p.id = :id and p.stock >= :qty
           """)
    int decrementStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") Instant now);
}