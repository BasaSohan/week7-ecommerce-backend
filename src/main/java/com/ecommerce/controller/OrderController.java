package com.ecommerce.controller;

import com.ecommerce.model.dto.OrderDTO;
import com.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for customer order management.
 *
 * <p>Endpoint summary:
 * <pre>
 *  GET    /api/orders                    – paginated list of the caller's orders
 *  POST   /api/orders                    – place a new order
 *  GET    /api/orders/{id}               – full detail for a single order
 *  PUT    /api/orders/{id}/cancel        – cancel a PENDING order
 *  GET    /api/orders/report/daily       – daily sales report (ADMIN)
 * </pre>
 *
 * <p>All mutating endpoints are protected by Spring Security; only authenticated
 * users can place or cancel orders. The daily report is restricted to ADMINs
 * via method-level security (configurable in {@link com.ecommerce.config.SecurityConfig}).
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * Returns a paginated, chronologically-descending list of orders for a user.
     *
     * <p>In a production system, {@code userId} would be extracted from the
     * JWT principal rather than passed as a query parameter.
     *
     * @param userId   the customer whose orders to list
     * @param pageable page number, size, and sort (default: 10 per page)
     * @return 200 with a page of order DTOs including line items
     */
    @GetMapping
    public ResponseEntity<Page<OrderDTO>> getUserOrders(
            @RequestParam Long userId,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(orderService.getOrdersByUser(userId, pageable));
    }

    /**
     * Returns the full detail for a single order, including all line items.
     *
     * @param id the order's primary key
     * @return 200 with the order DTO, or 404 if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderDTO> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    /**
     * Places a new order and atomically decrements stock for all requested items.
     *
     * <p>If any item has insufficient stock, the entire request is rejected with
     * HTTP 409 Conflict and no stock is consumed. See
     * {@link com.ecommerce.service.OrderService#createOrder} for the full
     * transaction design.
     *
     * @param dto validated order request (userId, items, shippingAddress)
     * @return 201 Created with the persisted order DTO including the order number
     */
    @PostMapping
    public ResponseEntity<OrderDTO> createOrder(@Valid @RequestBody OrderDTO dto) {
        OrderDTO created = orderService.createOrder(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Cancels a PENDING order and restores stock for all its line items.
     *
     * <p>Orders in SHIPPED or DELIVERED status cannot be cancelled via this
     * endpoint; an HTTP 400 Bad Request is returned in that case.
     *
     * @param id the order to cancel
     * @return 200 with the updated order DTO (status = CANCELLED)
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<OrderDTO> cancelOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    /**
     * Returns the daily sales report for the current calendar day.
     *
     * <p>Report rows contain: date, number of orders, and total revenue.
     * Intended for the admin dashboard; restrict to ADMIN role in SecurityConfig.
     *
     * @return 200 with a list of [date, count, revenue] rows
     */
    @GetMapping("/report/daily")
    public ResponseEntity<List<Object[]>> getDailySalesReport() {
        return ResponseEntity.ok(orderService.getDailySalesReport());
    }
}
