package com.ecommerce.model.entity;

import com.ecommerce.model.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Records a payment transaction for an {@link Order}.
 *
 * <p>One order has at most one payment record; the relationship is modelled
 * as a One-to-One owning side here (the {@code payments} table holds the FK).
 *
 * <p>The {@code transactionId} is the external reference returned by the
 * payment gateway (e.g. Stripe charge ID) and should be treated as
 * immutable once set.
 */
@Entity
@Table(
    name = "payments",
    indexes = {
        @Index(name = "idx_payment_order",       columnList = "order_id"),
        @Index(name = "idx_payment_transaction",  columnList = "transaction_id")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The order this payment settles.
     * Owning side of the One-to-One relationship – holds the FK column.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    /** Amount charged; must equal {@code order.totalAmount}. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    /**
     * Payment method used (e.g. "CREDIT_CARD", "UPI", "WALLET").
     * Stored as a free-form string for gateway flexibility.
     */
    @Column(nullable = false, length = 50)
    private String paymentMethod;

    /** Current status of this payment attempt. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    /**
     * External transaction reference from the payment gateway.
     * Used for reconciliation and refund operations.
     */
    @Column(length = 100)
    private String transactionId;

    /** Timestamp when the payment record was created. */
    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
