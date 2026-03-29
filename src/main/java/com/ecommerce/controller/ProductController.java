package com.ecommerce.controller;

import com.ecommerce.model.dto.ProductDTO;
import com.ecommerce.service.ProductService;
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
 * REST controller for product catalogue management.
 *
 * <p>Endpoint summary:
 * <pre>
 *  GET    /api/products              – paginated list with optional keyword filter
 *  GET    /api/products/{id}         – single product detail
 *  POST   /api/products              – create product (ADMIN only)
 *  PUT    /api/products/{id}         – update product (ADMIN only)
 *  DELETE /api/products/{id}         – delete product (ADMIN only)
 *  GET    /api/products/low-stock    – items below stock threshold (ADMIN only)
 * </pre>
 *
 * <p>All write endpoints validate the request body via {@code @Valid}; validation
 * errors are handled by {@link com.ecommerce.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * Lists products with optional keyword search and pagination.
     *
     * <p>Query parameters:
     * <ul>
     *   <li>{@code keyword} – optional; filters by name or description.</li>
     *   <li>{@code page}, {@code size}, {@code sort} – standard Spring pagination.</li>
     * </ul>
     *
     * @param keyword  optional search term
     * @param pageable pagination resolved from query string (default: 20 per page)
     * @return 200 with a page of product DTOs
     */
    @GetMapping
    public ResponseEntity<Page<ProductDTO>> getAllProducts(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {

        Page<ProductDTO> page = (keyword != null && !keyword.isBlank())
            ? productService.searchProducts(keyword, pageable)
            : productService.getAllProducts(pageable);

        return ResponseEntity.ok(page);
    }

    /**
     * Returns a single product by its ID.
     *
     * @param id the product's primary key from the URL path
     * @return 200 with the product DTO, or 404 if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProductDTO> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    /**
     * Creates a new product in the catalogue.
     *
     * <p>Requires ADMIN role (enforced by SecurityConfig).
     * Request body is validated via Bean Validation before the service is called.
     *
     * @param dto validated product data from the request body
     * @return 201 Created with the persisted product DTO
     */
    @PostMapping
    public ResponseEntity<ProductDTO> createProduct(@Valid @RequestBody ProductDTO dto) {
        ProductDTO created = productService.createProduct(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Updates an existing product's attributes.
     *
     * <p>Requires ADMIN role.
     *
     * @param id  the product to update
     * @param dto updated field values (all fields required for a full update)
     * @return 200 with the updated product DTO
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProductDTO> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductDTO dto) {
        return ResponseEntity.ok(productService.updateProduct(id, dto));
    }

    /**
     * Removes a product from the catalogue.
     *
     * <p>Requires ADMIN role.
     *
     * @param id the product to delete
     * @return 204 No Content on success
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Returns products whose stock is below the specified threshold.
     * Intended for the admin inventory dashboard.
     *
     * @param threshold stock count below which a product is flagged (default 10)
     * @return 200 with list of low-stock product DTOs
     */
    @GetMapping("/low-stock")
    public ResponseEntity<List<ProductDTO>> getLowStockProducts(
            @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(productService.getLowStockProducts(threshold));
    }
}
