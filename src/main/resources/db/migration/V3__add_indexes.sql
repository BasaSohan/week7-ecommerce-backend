-- =============================================================================
-- V3__add_indexes.sql
-- Performance indexes for the e-commerce schema.
--
-- Design principles applied here:
--
--   1. INDEX HIGH-CARDINALITY FOREIGN KEYS
--      Foreign key columns (user_id, product_id, order_id, category_id) are
--      indexed so JOIN operations avoid full table scans.
--
--   2. INDEX FILTER AND SORT COLUMNS
--      Columns that appear in WHERE clauses or ORDER BY expressions benefit
--      most from indexing (e.g. status, created_at, price, email).
--
--   3. UNIQUE INDEXES = CONSTRAINT + PERFORMANCE
--      Unique indexes enforce business rules AND speed up look-ups by email,
--      order_number, and transaction_id.
--
--   4. PARTIAL INDEXES FOR SELECTIVE PREDICATES
--      A partial index on orders(created_at) WHERE status != 'CANCELLED'
--      is smaller than a full index and better matches the most common queries.
--
--   5. COMPOSITE INDEX COLUMN ORDER
--      The leftmost column of a composite index should be the most selective
--      or the one most frequently used alone in WHERE clauses.
--
-- Run EXPLAIN ANALYZE after applying this migration and review any Seq Scans
-- on large tables; they indicate missing or unused indexes.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- users
-- -----------------------------------------------------------------------------

-- Fast authentication look-up by email (also enforces uniqueness at DB level)
-- Already created as UNIQUE in V1; adding a named index for clarity and
-- explicit control.
CREATE UNIQUE INDEX IF NOT EXISTS idx_user_email
    ON users (email);

-- -----------------------------------------------------------------------------
-- categories
-- -----------------------------------------------------------------------------

-- Fetching sub-categories for a given parent (navigation menu)
CREATE INDEX IF NOT EXISTS idx_category_parent
    ON categories (parent_category_id);

-- -----------------------------------------------------------------------------
-- products
-- -----------------------------------------------------------------------------

-- Most frequent query: filter products by category (catalogue page)
CREATE INDEX IF NOT EXISTS idx_product_category
    ON products (category_id);

-- Sorting the catalogue by price (price range filter, cheapest/expensive sort)
CREATE INDEX IF NOT EXISTS idx_product_price
    ON products (price);

-- Stock monitoring: find low-stock items quickly (admin dashboard)
CREATE INDEX IF NOT EXISTS idx_product_stock
    ON products (stock);

-- Full-text search support: GIN index on name for ILIKE '%keyword%' queries.
-- A standard B-tree index cannot accelerate leading-wildcard LIKE patterns;
-- use pg_trgm for production-grade trigram-based full-text search.
-- Requires: CREATE EXTENSION IF NOT EXISTS pg_trgm;
-- CREATE INDEX IF NOT EXISTS idx_product_name_trgm
--     ON products USING GIN (name gin_trgm_ops);
-- (Commented out: requires pg_trgm extension; enable if available in your cluster)

-- -----------------------------------------------------------------------------
-- orders
-- -----------------------------------------------------------------------------

-- The single most critical index: fetching all orders for a user, sorted by date
CREATE INDEX IF NOT EXISTS idx_order_user_created
    ON orders (user_id, created_at DESC);

-- Filter orders by workflow status (e.g. find all PENDING orders for batch processing)
CREATE INDEX IF NOT EXISTS idx_order_status
    ON orders (status);

-- Partial index: active orders only (excludes CANCELLED to keep the index smaller)
-- Optimises the most common operational query: "show me all live orders"
CREATE INDEX IF NOT EXISTS idx_order_active
    ON orders (created_at DESC)
    WHERE status NOT IN ('CANCELLED');

-- Daily sales reporting: range scan on created_at filtered by status
CREATE INDEX IF NOT EXISTS idx_order_created_at
    ON orders (created_at);

-- -----------------------------------------------------------------------------
-- order_items
-- -----------------------------------------------------------------------------

-- Loading all items for a given order (order detail page, JOIN in service layer)
CREATE INDEX IF NOT EXISTS idx_order_item_order
    ON order_items (order_id);

-- Reporting: how many times was a product purchased? (product sales analytics)
CREATE INDEX IF NOT EXISTS idx_order_item_product
    ON order_items (product_id);

-- Composite index for the most common JOIN pattern: order + product together
CREATE INDEX IF NOT EXISTS idx_order_item_order_product
    ON order_items (order_id, product_id);

-- -----------------------------------------------------------------------------
-- payments
-- -----------------------------------------------------------------------------

-- Look up a payment by its parent order (payment status check endpoint)
CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_order
    ON payments (order_id);

-- Webhook reconciliation: map an external gateway event to a local payment
CREATE INDEX IF NOT EXISTS idx_payment_transaction
    ON payments (transaction_id);

-- Reconciliation job: find all PENDING payments for polling
CREATE INDEX IF NOT EXISTS idx_payment_status
    ON payments (status)
    WHERE status = 'PENDING';

-- =============================================================================
-- STATISTICS UPDATE
-- Refresh planner statistics so the query planner immediately benefits from
-- the new indexes. In production this runs automatically via autovacuum; this
-- explicit call ensures the planner has fresh statistics right after migration.
-- =============================================================================
ANALYZE users;
ANALYZE categories;
ANALYZE products;
ANALYZE orders;
ANALYZE order_items;
ANALYZE payments;
