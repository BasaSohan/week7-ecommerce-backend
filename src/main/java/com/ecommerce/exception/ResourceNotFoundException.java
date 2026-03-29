package com.ecommerce.exception;

/**
 * Thrown when a requested resource (Product, Order, User, etc.) does not
 * exist in the database.
 *
 * <p>The global exception handler maps this to an HTTP 404 Not Found response.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * @param resourceType the entity type that was not found (e.g. "Product")
     * @param id           the identifier that was searched for
     */
    public ResourceNotFoundException(String resourceType, Long id) {
        super(String.format("%s with ID %d not found", resourceType, id));
    }
}
