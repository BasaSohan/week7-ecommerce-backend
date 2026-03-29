package com.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A single line item within an {@link Order}.
 *
 * <p>Both {@code unitPrice} and {@code subtotal} are snapshots taken at order
 * creation time. This ensures historical accuracy even when product prices
 * are updated after an order has been placed.
 */
@Entity
@Table(
    name = "order_items",
    indexes = {
        // Frequently queried when loading all items for a given order
        @Index(name = "idx_order_item_order",   columnList = "order_id"),
        @Index(name = "idx_order_item_product",  columnList = "product_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The parent order this line item belongs to. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /**
     * The product being purchased.
     * LAZY fetch to avoid a product join on every order-item query.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** Number of units ordered. Must be >= 1; validated in the service layer. */
    @Column(nullable = false)
    private Integer quantity;

    /** Price per unit at the time of purchase (snapshot). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /**
     * Pre-computed subtotal: {@code unitPrice × quantity}.
     * Storing this avoids repeated multiplication and simplifies reporting queries.
     */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;
}
