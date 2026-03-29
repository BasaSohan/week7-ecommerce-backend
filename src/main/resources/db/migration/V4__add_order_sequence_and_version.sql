-- =============================================================================
-- V4__add_order_sequence_and_version.sql
-- Adds a database sequence for crash-safe order number generation and an
-- optimistic-lock version column to the orders table.
--
-- Why a database sequence instead of an in-process counter?
--   • An in-process AtomicInteger resets to 1 on every application restart,
--     which would produce duplicate order numbers (ORD-20240125-001 twice).
--   • A DB sequence persists across restarts and multiple app instances, so
--     order numbers are always globally unique.
-- =============================================================================

-- Persistent, gap-tolerant sequence used to generate order numbers.
-- Starts at 1, increments by 1, and never wraps (NO CYCLE).
CREATE SEQUENCE IF NOT EXISTS order_seq
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;

COMMENT ON SEQUENCE order_seq IS
    'Backing sequence for human-readable order numbers (ORD-YYYYMMDD-NNNNNN). '
    'Never resets across restarts or multiple application instances.';

-- Optimistic-lock version column added to orders table.
-- Hibernate increments this on every UPDATE; if two concurrent transactions
-- attempt to update the same row, the second throws OptimisticLockException
-- and is automatically retried by the caller.
ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN orders.version IS
    'Hibernate optimistic-lock version. Prevents lost-update races on concurrent order modifications.';
