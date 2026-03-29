package com.ecommerce.service;

import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.ProductDTO;
import com.ecommerce.model.entity.Category;
import com.ecommerce.model.entity.Product;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for product catalogue management.
 *
 * <p>All public methods that modify state are annotated with
 * {@code @Transactional} to guarantee that database changes are atomic.
 * Read-only methods use {@code @Transactional(readOnly = true)}, which:
 * <ul>
 *   <li>Skips dirty-checking during the Hibernate flush phase (performance gain).</li>
 *   <li>Allows the JDBC driver to use a read replica if configured.</li>
 * </ul>
 *
 * <p>Caching is applied on individual product look-ups because the product
 * catalogue is read far more often than it is written. Cache entries are
 * evicted whenever a product is created, updated, or deleted.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    // ── Read Operations ────────────────────────────────────────────────────────

    /**
     * Returns all products with pagination support.
     *
     * @param pageable page and sort parameters from the request query string
     * @return a page of products mapped to DTOs
     */
    @Transactional(readOnly = true)
    public Page<ProductDTO> getAllProducts(Pageable pageable) {
        log.debug("Fetching product page: number={}, size={}", pageable.getPageNumber(), pageable.getPageSize());
        return productRepository.findAll(pageable).map(this::toDTO);
    }

    /**
     * Retrieves a single product by ID.
     *
     * <p>Results are cached under the key {@code productId}. Subsequent calls
     * with the same ID will be served from the in-process cache without
     * hitting the database.
     *
     * @param productId the product's primary key
     * @return the matching product DTO
     * @throws ResourceNotFoundException if no product with the given ID exists
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#productId")
    public ProductDTO getProductById(Long productId) {
        log.debug("Fetching product by ID: {}", productId);
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        return toDTO(product);
    }

    /**
     * Searches the catalogue by keyword (name or description) with pagination.
     *
     * @param keyword  the search term
     * @param pageable pagination parameters
     * @return matching products as a page of DTOs
     */
    @Transactional(readOnly = true)
    public Page<ProductDTO> searchProducts(String keyword, Pageable pageable) {
        log.debug("Searching products with keyword: '{}'", keyword);
        return productRepository.searchByKeyword(keyword, pageable).map(this::toDTO);
    }

    /**
     * Returns products with stock below the given threshold.
     * Used by the inventory dashboard to flag items for restocking.
     *
     * @param threshold stock level considered low (e.g. 10)
     * @return list of low-stock product DTOs
     */
    @Transactional(readOnly = true)
    public List<ProductDTO> getLowStockProducts(int threshold) {
        return productRepository.findLowStockProducts(threshold)
            .stream().map(this::toDTO).toList();
    }

    // ── Write Operations ───────────────────────────────────────────────────────

    /**
     * Creates a new product in the catalogue.
     *
     * <p>If a {@code categoryId} is supplied in the DTO, the category is
     * validated to exist before the product is saved.
     *
     * @param dto the product data from the request body
     * @return the persisted product as a DTO (includes the generated ID)
     */
    @Transactional
    public ProductDTO createProduct(ProductDTO dto) {
        log.info("Creating new product: {}", dto.getName());

        Product product = toEntity(dto);
        Product saved = productRepository.save(product);

        log.info("Product created with ID: {}", saved.getId());
        return toDTO(saved);
    }

    /**
     * Updates an existing product's attributes.
     *
     * <p>The cache entry for this product is evicted so that the next read
     * loads fresh data from the database.
     *
     * @param productId the ID of the product to update
     * @param dto       updated field values
     * @return the updated product DTO
     * @throws ResourceNotFoundException if no product with the given ID exists
     */
    @Transactional
    @CacheEvict(value = "products", key = "#productId")
    public ProductDTO updateProduct(Long productId, ProductDTO dto) {
        log.info("Updating product ID: {}", productId);

        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        // Apply only the fields that are present in the DTO
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        product.setStock(dto.getStock());

        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", dto.getCategoryId()));
            product.setCategory(category);
        }

        return toDTO(productRepository.save(product));
    }

    /**
     * Removes a product from the catalogue.
     *
     * <p>The corresponding cache entry is evicted to keep the cache consistent.
     *
     * @param productId the ID of the product to delete
     * @throws ResourceNotFoundException if no product with the given ID exists
     */
    @Transactional
    @CacheEvict(value = "products", key = "#productId")
    public void deleteProduct(Long productId) {
        log.info("Deleting product ID: {}", productId);
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
        productRepository.deleteById(productId);
    }

    // ── Mapping Helpers ───────────────────────────────────────────────────────

    /**
     * Maps a {@link Product} entity to a {@link ProductDTO}.
     * Separating mapping logic from business logic keeps each method focused.
     */
    private ProductDTO toDTO(Product p) {
        return ProductDTO.builder()
            .id(p.getId())
            .name(p.getName())
            .description(p.getDescription())
            .price(p.getPrice())
            .stock(p.getStock())
            .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
            .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
            .build();
    }

    /** Maps a {@link ProductDTO} to a new {@link Product} entity. */
    private Product toEntity(ProductDTO dto) {
        Category category = null;
        if (dto.getCategoryId() != null) {
            category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", dto.getCategoryId()));
        }
        return Product.builder()
            .name(dto.getName())
            .description(dto.getDescription())
            .price(dto.getPrice())
            .stock(dto.getStock())
            .category(category)
            .build();
    }
}
