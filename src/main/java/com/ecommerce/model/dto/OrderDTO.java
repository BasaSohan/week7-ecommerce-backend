package com.ecommerce.model.dto;

import com.ecommerce.model.enums.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for order creation requests and order detail responses.
 *
 * <p>On <em>request</em>: only {@code userId}, {@code items}, and
 * {@code shippingAddress} are required.
 * <br>
 * On <em>response</em>: all fields including {@code orderId}, {@code orderNumber},
 * {@code totalAmount}, {@code status}, and {@code createdAt} are populated.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDTO {

    private Long orderId;
    private String orderNumber;

    @NotNull(message = "User ID is required")
    private Long userId;

    /**
     * Line items to include in the order.
     * The list must contain at least one item, and each item is validated independently.
     */
    @NotEmpty(message = "Order must contain at least one item")
    @Valid
    private List<OrderItemDTO> items;

    private BigDecimal totalAmount;
    private OrderStatus status;

    @NotBlank(message = "Shipping address is required")
    @Size(max = 500)
    private String shippingAddress;

    private LocalDateTime createdAt;

    // ── Nested DTO for individual line items ──────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemDTO {

        private Long orderItemId;

        @NotNull(message = "Product ID is required")
        private Long productId;

        /** Populated in responses for display convenience. */
        private String productName;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        /** Unit price at time of purchase (response only). */
        private BigDecimal unitPrice;

        /** Calculated subtotal (response only). */
        private BigDecimal subtotal;
    }
}
