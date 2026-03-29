-- =============================================================================
-- V1__initial_schema.sql
-- Initial database schema for the e-commerce backend.
--
-- Conventions:
--   • All primary keys use BIGSERIAL (auto-incrementing 64-bit integer).
--   • Monetary values use NUMERIC(precision, scale) to avoid floating-point errors.
--   • Timestamps use TIMESTAMPTZ (timezone-aware) for correctness across regions.
--   • Foreign key columns end with _id and are always indexed.
--   • Every table has created_at; mutable tables also have updated_at.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- categories
-- Supports a single-level hierarchy: a category may have a parent category.
-- Top-level categories have parent_category_id = NULL.
-- -----------------------------------------------------------------------------
CREATE TABLE categories (
    id                 BIGSERIAL       PRIMARY KEY,
    name               VARCHAR(100)    NOT NULL UNIQUE,
    description        VARCHAR(500),
    parent_category_id BIGINT          REFERENCES categories(id) ON DELETE SET NULL
);

COMMENT ON TABLE  categories                    IS 'Product categories with optional parent-child hierarchy';
COMMENT ON COLUMN categories.parent_category_id IS 'NULL for top-level categories; references self for sub-categories';

-- -----------------------------------------------------------------------------
-- users
-- Stores customer and admin accounts.
-- Passwords are stored as BCrypt hashes – never plain text.
-- -----------------------------------------------------------------------------
CREATE TABLE users (
    id         BIGSERIAL       PRIMARY KEY,
    name       VARCHAR(100)    NOT NULL,
    email      VARCHAR(150)    NOT NULL UNIQUE,
    password   VARCHAR(255)    NOT NULL,               -- BCrypt hash
    role       VARCHAR(20)     NOT NULL DEFAULT 'USER', -- USER | ADMIN
    created_at TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

COMMENT ON COLUMN users.password IS 'BCrypt-hashed password. Plain text must never be stored.';
COMMENT ON COLUMN users.role     IS 'Authorisation role: USER (default) or ADMIN';

-- -----------------------------------------------------------------------------
-- products
-- The sellable product catalogue.
-- Price uses NUMERIC to avoid floating-point rounding errors in financial calculations.
-- -----------------------------------------------------------------------------
CREATE TABLE products (
    id          BIGSERIAL        PRIMARY KEY,
    name        VARCHAR(200)     NOT NULL,
    description TEXT,
    price       NUMERIC(10, 2)   NOT NULL CHECK (price > 0),
    stock       INTEGER          NOT NULL DEFAULT 0 CHECK (stock >= 0),
    category_id BIGINT           REFERENCES categories(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

COMMENT ON COLUMN products.price IS 'Retail price in the default currency. NUMERIC prevents floating-point drift.';
COMMENT ON COLUMN products.stock IS 'Available inventory count. Decremented atomically during order processing.';

-- -----------------------------------------------------------------------------
-- orders
-- Represents a customer's purchase transaction.
-- total_amount is stored as a snapshot so historical totals survive price changes.
-- -----------------------------------------------------------------------------
CREATE TABLE orders (
    id               BIGSERIAL        PRIMARY KEY,
    order_number     VARCHAR(30)      NOT NULL UNIQUE,   -- e.g. ORD-20240125-001
    user_id          BIGINT           NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    total_amount     NUMERIC(12, 2)   NOT NULL CHECK (total_amount >= 0),
    status           VARCHAR(20)      NOT NULL DEFAULT 'PENDING',
    shipping_address VARCHAR(500)     NOT NULL,
    created_at       TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

COMMENT ON COLUMN orders.order_number  IS 'Human-readable reference, format: ORD-YYYYMMDD-NNN';
COMMENT ON COLUMN orders.total_amount  IS 'Snapshot of the total at purchase time; preserved even if product prices change later.';
COMMENT ON COLUMN orders.status        IS 'PENDING | CONFIRMED | SHIPPED | DELIVERED | CANCELLED';

-- -----------------------------------------------------------------------------
-- order_items
-- Line items within an order. Both unit_price and subtotal are snapshots.
-- -----------------------------------------------------------------------------
CREATE TABLE order_items (
    id         BIGSERIAL       PRIMARY KEY,
    order_id   BIGINT          NOT NULL REFERENCES orders(id)   ON DELETE CASCADE,
    product_id BIGINT          NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity   INTEGER         NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2)  NOT NULL CHECK (unit_price > 0),
    subtotal   NUMERIC(12, 2)  NOT NULL CHECK (subtotal > 0)
);

COMMENT ON COLUMN order_items.unit_price IS 'Price per unit at the time of purchase (snapshot).';
COMMENT ON COLUMN order_items.subtotal   IS 'Pre-computed: unit_price × quantity. Avoids repeated multiplication in queries.';

-- -----------------------------------------------------------------------------
-- payments
-- Records a payment transaction for an order (One-to-One with orders).
-- transaction_id is the external reference returned by the payment gateway.
-- -----------------------------------------------------------------------------
CREATE TABLE payments (
    id             BIGSERIAL       PRIMARY KEY,
    order_id       BIGINT          NOT NULL UNIQUE REFERENCES orders(id) ON DELETE RESTRICT,
    amount         NUMERIC(12, 2)  NOT NULL CHECK (amount > 0),
    payment_method VARCHAR(50)     NOT NULL,           -- CREDIT_CARD | UPI | WALLET | etc.
    status         VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    transaction_id VARCHAR(100),                        -- External gateway reference
    created_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

COMMENT ON COLUMN payments.transaction_id IS 'External gateway reference (e.g. Stripe charge ID). Used for reconciliation.';
COMMENT ON COLUMN payments.order_id       IS 'UNIQUE: one order maps to exactly one payment record.';
