package com.ecommerce.service;

import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.OrderDTO;
import com.ecommerce.model.entity.Order;
import com.ecommerce.model.entity.OrderItem;
import com.ecommerce.model.entity.Product;
import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Business logic for creating and managing customer orders.
 *
 * <h3>Transaction design</h3>
 * <p>{@link #createOrder} wraps the entire order-creation workflow in a single
 * database transaction. This guarantees that:
 * <ol>
 *   <li>Stock is only decremented after the order record is successfully written.</li>
 *   <li>If any step fails (e.g. insufficient stock), all changes are rolled back
 *       and no stock is consumed.</li>
 *   <li>Concurrent orders for the same product are serialised at the database
 *       level via the pessimistic {@code UPDATE … SET stock = stock - ?} statement,
 *       preventing overselling.</li>
 * </ol>
 *
 * <h3>Order number generation</h3>
 * <p>Order numbers are generated using a PostgreSQL database sequence
 * ({@code order_seq}), which guarantees uniqueness across application restarts
 * and multiple instances. Format: {@code ORD-YYYYMMDD-NNNNNN}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository  orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository   userRepository;

    // ── Read Operations ────────────────────────────────────────────────────────

    /**
     * Returns paginated orders for a specific user, newest first.
     *
     * @param userId   the customer's ID
     * @param pageable pagination parameters
     * @return page of order DTOs with line items populated
     */
    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrdersByUser(Long userId, Pageable pageable) {
        log.debug("Fetching orders for user ID: {}", userId);
        return orderRepository.findByUserIdWithItems(userId, pageable)
            .map(this::toDTO);
    }

    /**
     * Returns the full detail for a single order.
     *
     * @param orderId the order's primary key
     * @return the order DTO with all line items and product details
     * @throws ResourceNotFoundException if no order exists with the given ID
     */
    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long orderId) {
        log.debug("Fetching order ID: {}", orderId);
        Order order = orderRepository.findByIdWithItems(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return toDTO(order);
    }

    /**
     * Returns a daily sales report for the current day.
     *
     * @return list of [date, count, revenue] rows as object arrays
     */
    @Transactional(readOnly = true)
    public List<Object[]> getDailySalesReport() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = startOfDay.plusDays(1).minusNanos(1);
        return orderRepository.getDailySalesReport(startOfDay, endOfDay);
    }

    // ── Write Operations ───────────────────────────────────────────────────────

    /**
     * Creates a new order and atomically decrements stock for each line item.
     *
     * <p>The method is {@code @Transactional}: if <em>any</em> product is out
     * of stock, an {@link InsufficientStockException} is thrown and the entire
     * transaction rolls back. No partial orders are ever persisted.
     *
     * @param dto the order request containing userId, items, and shippingAddress
     * @return the persisted order as a DTO, including the generated order number
     * @throws ResourceNotFoundException   if the user or any product is not found
     * @throws InsufficientStockException  if any product has insufficient stock
     */
    @Transactional
    public OrderDTO createOrder(OrderDTO dto) {
        log.info("Creating order for user ID: {}", dto.getUserId());

        // ── 1. Load the customer ───────────────────────────────────────────────
        User user = userRepository.findById(dto.getUserId())
            .orElseThrow(() -> new ResourceNotFoundException("User", dto.getUserId()));

        // ── 2. Build line items and validate stock ─────────────────────────────
        List<OrderItem> items    = new ArrayList<>();
        BigDecimal      total    = BigDecimal.ZERO;

        for (OrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            Product product = productRepository.findById(itemDTO.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", itemDTO.getProductId()));

            // Guard: reject the entire order if any item cannot be fulfilled
            if (product.getStock() < itemDTO.getQuantity()) {
                throw new InsufficientStockException(
                    product.getId(), itemDTO.getQuantity(), product.getStock()
                );
            }

            BigDecimal subtotal = product.getPrice()
                .multiply(BigDecimal.valueOf(itemDTO.getQuantity()));

            items.add(OrderItem.builder()
                .product(product)
                .quantity(itemDTO.getQuantity())
                .unitPrice(product.getPrice())
                .subtotal(subtotal)
                .build());

            total = total.add(subtotal);
        }

        // ── 3. Persist the order (items cascade automatically) ────────────────
        Order order = Order.builder()
            .user(user)
            .orderNumber(generateOrderNumber())
            .totalAmount(total)
            .shippingAddress(dto.getShippingAddress())
            .status(OrderStatus.PENDING)
            .build();

        items.forEach(item -> item.setOrder(order));
        order.getItems().addAll(items);

        Order saved = orderRepository.save(order);

        // ── 4. Decrement stock atomically via a single UPDATE statement ────────
        // Runs AFTER the order is saved so a stock decrement is never orphaned
        // without a corresponding order record.
        for (OrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            productRepository.decrementStock(itemDTO.getProductId(), itemDTO.getQuantity());
        }

        log.info("Order created: {} (total: {})", saved.getOrderNumber(), saved.getTotalAmount());
        return toDTO(saved);
    }

    /**
     * Cancels an order if it is still in {@code PENDING} or {@code CONFIRMED} status.
     *
     * <p>Stock is restored for all items upon cancellation. Both the status
     * update and the stock restoration happen in the same transaction.
     *
     * @param orderId the order to cancel
     * @return the updated order DTO with status CANCELLED
     * @throws ResourceNotFoundException if the order does not exist
     * @throws IllegalStateException     if the order has already been shipped or delivered
     */
    @Transactional
    public OrderDTO cancelOrder(Long orderId) {
        log.info("Cancelling order ID: {}", orderId);

        Order order = orderRepository.findByIdWithItems(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        if (order.getStatus() == OrderStatus.SHIPPED ||
            order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException(
                "Cannot cancel order " + orderId + " with status " + order.getStatus()
            );
        }

        // Restore stock for each line item using atomic increment (mirrors createOrder's decrement)
        order.getItems().forEach(item ->
            productRepository.incrementStock(item.getProduct().getId(), item.getQuantity())
        );

        order.setStatus(OrderStatus.CANCELLED);
        return toDTO(orderRepository.save(order));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Generates a unique, date-prefixed order number backed by a DB sequence.
     * Format: {@code ORD-YYYYMMDD-NNNNNN}
     *
     * <p>Using a database sequence (via {@link ProductRepository#nextOrderSequence()})
     * guarantees uniqueness across application restarts and multiple instances,
     * unlike an in-process {@code AtomicInteger} which resets on restart.
     */
    private String generateOrderNumber() {
        long seq = orderRepository.nextOrderSequence();
        return String.format("ORD-%s-%06d",
            LocalDate.now().toString().replace("-", ""),
            seq);
    }

    /** Maps an {@link Order} entity to an {@link OrderDTO}. */
    private OrderDTO toDTO(Order o) {
        List<OrderDTO.OrderItemDTO> itemDTOs = o.getItems().stream()
            .map(item -> OrderDTO.OrderItemDTO.builder()
                .orderItemId(item.getId())
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build())
            .toList();

        return OrderDTO.builder()
            .orderId(o.getId())
            .orderNumber(o.getOrderNumber())
            .userId(o.getUser().getId())
            .items(itemDTOs)
            .totalAmount(o.getTotalAmount())
            .status(o.getStatus())
            .shippingAddress(o.getShippingAddress())
            .createdAt(o.getCreatedAt())
            .build();
    }
}
