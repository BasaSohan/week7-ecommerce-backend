package com.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a sellable product in the catalogue.
 *
 * <p>Key design decisions:
 * <ul>
 *   <li>Price uses {@link BigDecimal} (not {@code double}) to prevent
 *       floating-point rounding errors in monetary calculations.</li>
 *   <li>Stock is an {@code int}; negative values are rejected at the service
 *       layer before persisting.</li>
 *   <li>Category is loaded {@code LAZY} to avoid a join on every product
 *       query; use JOIN FETCH when category data is required.</li>
 * </ul>
 */
@Entity
@Table(
    name = "products",
    indexes = {
        // Partial index for active (non-deleted) products – speeds up catalogue queries
        @Index(name = "idx_product_category", columnList = "category_id"),
        @Index(name = "idx_product_name",     columnList = "name")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    /** Detailed product description; stored as TEXT to allow longer content. */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * Retail price.
     * {@code precision = 10, scale = 2} supports values up to 99,999,999.99.
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /**
     * Available inventory count.
     * This field is updated within a {@code @Transactional} block during order
     * processing to guarantee atomicity and prevent overselling.
     */
    @Column(nullable = false)
    private Integer stock;

    /**
     * Category this product belongs to.
     * Many products can share one category (Many-to-One).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
