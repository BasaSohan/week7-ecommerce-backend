package com.ecommerce.controller;

import com.ecommerce.model.entity.Payment;
import com.ecommerce.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for payment processing operations.
 *
 * <p>Endpoint summary:
 * <pre>
 *  POST   /api/payments/{orderId}   – process payment for a PENDING order
 *  GET    /api/payments/{orderId}   – retrieve payment status for an order
 * </pre>
 *
 * <p>Payment processing integrates with an external gateway (stubbed in
 * {@link com.ecommerce.service.PaymentService}). The controller is kept
 * intentionally thin – it delegates all business logic to the service layer
 * so that gateway integrations can be swapped without touching HTTP concerns.
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Initiates payment for a given order.
     *
     * <p>The order must be in {@code PENDING} status. On success, the order
     * is transitioned to {@code CONFIRMED} and a {@link Payment} record is
     * created with a gateway transaction ID.
     *
     * @param orderId       the order to pay for (path variable)
     * @param paymentMethod the method string, e.g. "CREDIT_CARD" or "UPI"
     *                      (query parameter)
     * @return 200 with the persisted payment entity
     */
    @PostMapping("/{orderId}")
    public ResponseEntity<Payment> processPayment(
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "CREDIT_CARD") String paymentMethod) {
        Payment payment = paymentService.processPayment(orderId, paymentMethod);
        return ResponseEntity.ok(payment);
    }
}
