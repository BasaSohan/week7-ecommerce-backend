package com.ecommerce.exception;

/**
 * Thrown when an order cannot be fulfilled because a product's available
 * stock is less than the requested quantity.
 *
 * <p>This is a runtime (unchecked) exception so that it propagates naturally
 * through the service layer and is caught by the global exception handler,
 * which converts it to an HTTP 409 Conflict response.
 */
public class InsufficientStockException extends RuntimeException {

    /**
     * Constructs the exception with a descriptive message.
     *
     * @param productId the ID of the product with insufficient stock
     * @param requested the quantity requested by the customer
     * @param available the actual stock available at the time of the request
     */
    public InsufficientStockException(Long productId, int requested, int available) {
        super(String.format(
            "Insufficient stock for product ID %d: requested %d, available %d",
            productId, requested, available
        ));
    }
}
