package com.stockflow.repository;

import com.stockflow.entity.Order;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    boolean existsByCustomer_CustomerId(Long customerId);

    List<Order> findByCustomer_CustomerIdOrderByOrderDateDesc(Long customerId);

    List<Order> findByStatusOrderByOrderDateDesc(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select purchaseOrder from Order purchaseOrder where purchaseOrder.orderId = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);
}
