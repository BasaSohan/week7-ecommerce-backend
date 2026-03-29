package com.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Data Transfer Object for {@code Product} create / update requests and responses.
 *
 * <p>DTOs act as an anti-corruption layer:
 * <ul>
 *   <li>They prevent JPA entity internals from leaking into the API contract.</li>
 *   <li>They carry validation annotations that are meaningless on entities.</li>
 *   <li>They allow the request and response shapes to diverge when needed.</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDTO {

    /** Present in responses; absent (or null) in create requests. */
    private Long id;

    @NotBlank(message = "Product name must not be blank")
    @Size(max = 200, message = "Product name must be at most 200 characters")
    private String name;

    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Price format: up to 8 integer digits and 2 decimal places")
    private BigDecimal price;

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    /** ID of the category this product belongs to. */
    private Long categoryId;

    /** Category name; populated in responses for display convenience. */
    private String categoryName;
}
