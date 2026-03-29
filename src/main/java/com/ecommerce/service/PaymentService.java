package com.ecommerce.service;

import com.ecommerce.exception.PaymentFailedException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.entity.Order;
import com.ecommerce.model.entity.Payment;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.model.enums.PaymentStatus;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Handles payment processing for orders.
 *
 * <p>The current implementation simulates a payment gateway with a
 * stub that always succeeds (for development / testing purposes).
 * In production, replace {@link #chargeGateway} with a real API call
 * to your payment provider (e.g. Stripe, Razorpay, PayU).
 *
 * <p><strong>Transaction design</strong>: {@link #processPayment} runs
 * in a single transaction. If the gateway call succeeds but the database
 * write fails, the transaction rolls back. The payment provider may have
 * already charged the card in that edge case – this is handled by the
 * idempotency key / reconciliation job outside this service.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository   orderRepository;

    /**
     * Processes a payment for the given order.
     *
     * <ol>
     *   <li>Loads and validates the order (must be in PENDING status).</li>
     *   <li>Calls the payment gateway (stubbed here).</li>
     *   <li>Persists the payment record and updates the order status to CONFIRMED.</li>
     * </ol>
     *
     * @param orderId       the order to pay for
     * @param paymentMethod the method string (e.g. "CREDIT_CARD", "UPI")
     * @return the persisted {@link Payment} entity
     * @throws ResourceNotFoundException if the order does not exist
     * @throws PaymentFailedException    if the gateway rejects the payment
     */
    @Transactional
    public Payment processPayment(Long orderId, String paymentMethod) {
        log.info("Processing {} payment for order ID: {}", paymentMethod, orderId);

        // ── Load the order ────────────────────────────────────────────────────
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                "Cannot process payment for order " + orderId +
                " with status " + order.getStatus()
            );
        }

        // ── Call the payment gateway ──────────────────────────────────────────
        String transactionId = chargeGateway(order.getTotalAmount().doubleValue(), paymentMethod);

        // ── Persist the payment record ────────────────────────────────────────
        Payment payment = Payment.builder()
            .order(order)
            .amount(order.getTotalAmount())
            .paymentMethod(paymentMethod)
            .status(PaymentStatus.COMPLETED)
            .transactionId(transactionId)
            .build();

        // Promote the order to CONFIRMED now that payment is secured
        order.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(order);

        Payment saved = paymentRepository.save(payment);
        log.info("Payment {} completed for order {}", transactionId, order.getOrderNumber());
        return saved;
    }

    /**
     * Stub payment gateway – replace with a real provider SDK in production.
     *
     * <p>Simulates a success path by returning a random UUID as the
     * transaction reference. In a real implementation this would make an
     * HTTPS call to the provider's API and handle error codes.
     *
     * @param amount        the charge amount
     * @param paymentMethod the method to charge
     * @return a transaction reference ID
     * @throws PaymentFailedException on simulated or real gateway failure
     */
    private String chargeGateway(double amount, String paymentMethod) {
        // TODO: replace with real gateway call (e.g. Stripe.chargeCard(...))
        log.debug("Gateway stub: charging {} via {}", amount, paymentMethod);
        return "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
