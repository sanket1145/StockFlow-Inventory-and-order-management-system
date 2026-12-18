package com.stockflow.repository;

import com.stockflow.entity.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    boolean existsByProduct_ProductId(Long productId);

    List<StockMovement> findByProduct_ProductIdOrderByCreatedAtDesc(Long productId);
}
