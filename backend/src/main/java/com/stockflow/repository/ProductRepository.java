package com.stockflow.repository;

import com.stockflow.entity.Product;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByCategory_CategoryId(Long categoryId);

    boolean existsByProductCode(String productCode);

    boolean existsByProductCodeAndProductIdNot(String productCode, Long productId);

    List<Product> findByCategory_CategoryId(Long categoryId);

    List<Product> findByProductNameContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
            String productName, String productCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select product from Product product where product.productId = :productId")
    Optional<Product> findByIdForUpdate(@Param("productId") Long productId);
}
