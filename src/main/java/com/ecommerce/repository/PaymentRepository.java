package com.ecommerce.repository;

import com.ecommerce.model.entity.Payment;
import com.ecommerce.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Data-access layer for {@link Payment} entities.
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Retrieves the payment associated with a specific order.
     *
     * @param orderId the FK to the orders table
     * @return the payment record, or empty if not found
     */
    Optional<Payment> findByOrderId(Long orderId);

    /**
     * Looks up a payment by the external gateway transaction ID.
     *
     * <p>Used during webhook callbacks from the payment provider to correlate
     * the incoming event with a local payment record.
     *
     * @param transactionId the external reference (e.g. Stripe charge ID)
     * @return matching payment, or empty
     */
    Optional<Payment> findByTransactionId(String transactionId);

    /**
     * Returns all payments in a given status.
     *
     * <p>Useful for reconciliation jobs that periodically poll PENDING payments
     * to check their final status with the gateway.
     *
     * @param status the payment status to filter by
     * @return list of matching payments
     */
    List<Payment> findByStatus(PaymentStatus status);
}
