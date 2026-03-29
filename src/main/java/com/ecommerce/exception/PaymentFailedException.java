package com.ecommerce.exception;

/**
 * Thrown when a payment gateway operation fails (e.g. declined card,
 * network timeout, or invalid credentials).
 *
 * <p>When this exception escapes the service layer, the global handler maps
 * it to an HTTP 402 Payment Required response.
 */
public class PaymentFailedException extends RuntimeException {

    /**
     * @param orderId the order for which payment was attempted
     * @param reason  the human-readable failure reason returned by the gateway
     */
    public PaymentFailedException(Long orderId, String reason) {
        super(String.format("Payment failed for order ID %d: %s", orderId, reason));
    }
}
