package com.ecommerce.repository;

import com.ecommerce.model.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data-access layer for {@link Product} entities.
 *
 * <p>Extends {@link JpaRepository} for standard CRUD operations and adds
 * custom query methods for catalogue filtering, search, and inventory management.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    /**
     * Full-text keyword search across product names and descriptions.
     * Uses JPQL LOWER() + LIKE for case-insensitive matching.
     */
    @Query("""
        SELECT p FROM Product p
        WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
        """)
    Page<Product> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    Page<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.stock < :threshold ORDER BY p.stock ASC")
    List<Product> findLowStockProducts(@Param("threshold") int threshold);

    /**
     * Atomically decrements a product's stock by the given quantity.
     *
     * <p>Using a single UPDATE statement prevents lost-update race conditions
     * when multiple transactions run concurrently. Must be called within a
     * {@code @Transactional} method.
     *
     * @param productId the product to decrement
     * @param quantity  the number of units to deduct
     */
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity WHERE p.id = :productId")
    void decrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /**
     * Atomically restores (increments) a product's stock on order cancellation.
     *
     * <p>Mirrors {@link #decrementStock} — called by the cancel-order flow
     * to return units to inventory within the same transaction.
     *
     * @param productId the product to restore
     * @param quantity  the number of units to add back
     */
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock + :quantity WHERE p.id = :productId")
    void incrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
