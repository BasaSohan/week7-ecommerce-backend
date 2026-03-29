package com.ecommerce.model.enums;

/**
 * Represents the outcome of a payment attempt.
 */
public enum PaymentStatus {
    /** Payment has been initiated but not yet confirmed by the gateway. */
    PENDING,
    /** Payment gateway confirmed successful charge. */
    COMPLETED,
    /** Payment gateway rejected or the charge failed. */
    FAILED,
    /** A previously completed payment was reversed or refunded. */
    REFUNDED
}
