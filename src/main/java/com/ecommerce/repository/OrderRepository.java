package com.ecommerce.repository;

import com.ecommerce.model.entity.Order;
import com.ecommerce.model.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Data-access layer for {@link Order} entities.
 *
 * <p>Several methods use JOIN FETCH to pre-load related collections in a
 * single query, avoiding the N+1 select problem that would occur if
 * lazy-loaded associations were accessed outside an open transaction.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.product
        WHERE o.user.id = :userId
        ORDER BY o.createdAt DESC
        """)
    Page<Order> findByUserIdWithItems(@Param("userId") Long userId, Pageable pageable);

    @Query("""
        SELECT o FROM Order o
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.product
        WHERE o.id = :orderId
        """)
    Optional<Order> findByIdWithItems(@Param("orderId") Long orderId);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Aggregates total sales revenue for a given date range.
     * Uses enum constants (not string literals) to stay type-safe.
     */
    @Query("""
        SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
        WHERE o.createdAt BETWEEN :start AND :end
          AND o.status IN (
              com.ecommerce.model.enums.OrderStatus.CONFIRMED,
              com.ecommerce.model.enums.OrderStatus.SHIPPED,
              com.ecommerce.model.enums.OrderStatus.DELIVERED
          )
        """)
    BigDecimal calculateRevenueBetween(
        @Param("start") LocalDateTime start,
        @Param("end")   LocalDateTime end
    );

    /**
     * Daily sales report: [date, orderCount, totalRevenue].
     * Uses enum constants instead of string literals for type safety.
     */
    @Query("""
        SELECT CAST(o.createdAt AS date), COUNT(o), SUM(o.totalAmount)
        FROM Order o
        WHERE o.createdAt BETWEEN :start AND :end
          AND o.status IN (
              com.ecommerce.model.enums.OrderStatus.CONFIRMED,
              com.ecommerce.model.enums.OrderStatus.SHIPPED,
              com.ecommerce.model.enums.OrderStatus.DELIVERED
          )
        GROUP BY CAST(o.createdAt AS date)
        ORDER BY CAST(o.createdAt AS date)
        """)
    List<Object[]> getDailySalesReport(
        @Param("start") LocalDateTime start,
        @Param("end")   LocalDateTime end
    );

    /**
     * Pulls the next value from the PostgreSQL {@code order_seq} sequence.
     * Used to generate unique, restart-safe order numbers.
     *
     * <p>A native query is required because JPQL has no sequence function.
     * This is safe: the sequence is defined in V4 migration and is idempotent.
     */
    @Query(value = "SELECT nextval('order_seq')", nativeQuery = true)
    long nextOrderSequence();
}
