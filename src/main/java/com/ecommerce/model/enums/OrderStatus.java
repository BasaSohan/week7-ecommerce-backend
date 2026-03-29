package com.ecommerce.model.enums;

/**
 * Lifecycle states of a customer order.
 *
 * <p>State machine:
 * <pre>
 *  PENDING → CONFIRMED → SHIPPED → DELIVERED
 *     └────────────────────────────→ CANCELLED
 * </pre>
 */
public enum OrderStatus {
    /** Order has been created but not yet confirmed or paid. */
    PENDING,
    /** Payment confirmed; order is being prepared for dispatch. */
    CONFIRMED,
    /** Order has been dispatched to the courier. */
    SHIPPED,
    /** Order was delivered successfully to the customer. */
    DELIVERED,
    /** Order was cancelled before shipment. Stock is restored. */
    CANCELLED
}
