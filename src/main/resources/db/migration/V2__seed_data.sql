-- =============================================================================
-- V2__seed_data.sql
-- Seed data for development and demonstration purposes.
--
-- Includes:
--   • 12 product categories (3 top-level, 9 sub-categories)
--   • 2 users  (1 admin, 1 customer) with BCrypt-hashed passwords
--   • 10 products across multiple categories
--   • 3 sample orders with line items and payments
--
-- Password for ALL seed users is: Password123!
-- BCrypt hash generated with strength 10.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Categories
-- -----------------------------------------------------------------------------
INSERT INTO categories (name, description, parent_category_id) VALUES
    ('Electronics',    'Electronic devices and accessories',          NULL),
    ('Clothing',       'Men''s and women''s apparel',                 NULL),
    ('Books',          'Physical and digital books',                  NULL);

-- Sub-categories reference the top-level categories inserted above
INSERT INTO categories (name, description, parent_category_id) VALUES
    ('Audio',          'Headphones, speakers, and audio accessories', (SELECT id FROM categories WHERE name = 'Electronics')),
    ('Cables & Hubs',  'USB, HDMI, and other connectivity products',  (SELECT id FROM categories WHERE name = 'Electronics')),
    ('Smartphones',    'Mobile phones and accessories',               (SELECT id FROM categories WHERE name = 'Electronics')),
    ('Men''s Apparel', 'Shirts, trousers, and suits for men',         (SELECT id FROM categories WHERE name = 'Clothing')),
    ('Women''s Apparel','Dresses, tops, and skirts for women',        (SELECT id FROM categories WHERE name = 'Clothing')),
    ('Tech Books',     'Programming, architecture, and data books',   (SELECT id FROM categories WHERE name = 'Books')),
    ('Fiction',        'Novels, short stories, and literary fiction', (SELECT id FROM categories WHERE name = 'Books')),
    ('Non-Fiction',    'Biographies, self-help, and business books',  (SELECT id FROM categories WHERE name = 'Books')),
    ('Accessories',    'Bags, cases, and other accessories',          NULL);

-- -----------------------------------------------------------------------------
-- Users
-- All passwords are "Password123!" – BCrypt hash (10 rounds)
-- -----------------------------------------------------------------------------
INSERT INTO users (name, email, password, role) VALUES
    ('Admin User',   'admin@ecommerce.com',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN'),
    ('Alice Johnson','alice@example.com',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'USER'),
    ('Bob Smith',    'bob@example.com',       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'USER');

-- -----------------------------------------------------------------------------
-- Products
-- -----------------------------------------------------------------------------
INSERT INTO products (name, description, price, stock, category_id) VALUES
    ('Sony WH-1000XM5 Headphones',
     'Industry-leading noise cancellation with 30-hour battery life and multipoint connection.',
     349.99, 45,
     (SELECT id FROM categories WHERE name = 'Audio')),

    ('Apple AirPods Pro (2nd Gen)',
     'Active noise cancellation, Adaptive Transparency, and Personalized Spatial Audio.',
     249.99, 60,
     (SELECT id FROM categories WHERE name = 'Audio')),

    ('Anker USB-C to USB-C Cable (6ft)',
     '100W fast charging, 10Gbps data transfer, compatible with USB 3.2 Gen 2.',
     19.99, 200,
     (SELECT id FROM categories WHERE name = 'Cables & Hubs')),

    ('Anker 7-in-1 USB-C Hub',
     '4K HDMI, 100W PD, SD/microSD, 3× USB-A 3.0 ports in an aluminium chassis.',
     49.99, 80,
     (SELECT id FROM categories WHERE name = 'Cables & Hubs')),

    ('Samsung Galaxy S24',
     '6.2" Dynamic AMOLED, Snapdragon 8 Gen 3, 50MP triple camera system.',
     799.99, 30,
     (SELECT id FROM categories WHERE name = 'Smartphones')),

    ('Clean Code by Robert C. Martin',
     'A handbook of agile software craftsmanship covering naming, functions, and TDD.',
     39.99, 120,
     (SELECT id FROM categories WHERE name = 'Tech Books')),

    ('Designing Data-Intensive Applications',
     'The big ideas behind reliable, scalable, and maintainable systems.',
     54.99, 95,
     (SELECT id FROM categories WHERE name = 'Tech Books')),

    ('The Great Gatsby by F. Scott Fitzgerald',
     'A 1925 novel set in the Jazz Age exploring themes of wealth and the American Dream.',
     14.99, 150,
     (SELECT id FROM categories WHERE name = 'Fiction')),

    ('Men''s Classic Oxford Shirt',
     '100% premium cotton, tailored fit, available in 6 colours.',
     59.99, 75,
     (SELECT id FROM categories WHERE name = 'Men''s Apparel')),

    ('Leather Laptop Backpack',
     'Genuine leather, fits 15.6" laptops, TSA-approved, with USB charging port.',
     129.99, 40,
     (SELECT id FROM categories WHERE name = 'Accessories'));

-- -----------------------------------------------------------------------------
-- Sample Orders
-- -----------------------------------------------------------------------------

-- Order 1: Alice buys headphones and a USB hub
INSERT INTO orders (order_number, user_id, total_amount, status, shipping_address)
VALUES ('ORD-20240125-001',
        (SELECT id FROM users WHERE email = 'alice@example.com'),
        399.98, 'DELIVERED',
        '42 Maple Street, Springfield, IL 62701, USA');

INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal)
VALUES
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240125-001'),
     (SELECT id FROM products WHERE name = 'Sony WH-1000XM5 Headphones'), 1, 349.99, 349.99),
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240125-001'),
     (SELECT id FROM products WHERE name = 'Anker USB-C to USB-C Cable (6ft)'), 1, 19.99, 19.99);

INSERT INTO payments (order_id, amount, payment_method, status, transaction_id)
VALUES ((SELECT id FROM orders WHERE order_number = 'ORD-20240125-001'),
        369.98, 'CREDIT_CARD', 'COMPLETED', 'TXN-STRIPE-4A2B3C4D5E6F');

-- Order 2: Bob buys a phone and two books
INSERT INTO orders (order_number, user_id, total_amount, status, shipping_address)
VALUES ('ORD-20240126-002',
        (SELECT id FROM users WHERE email = 'bob@example.com'),
        894.97, 'CONFIRMED',
        '7 Oak Avenue, Austin, TX 78701, USA');

INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal)
VALUES
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240126-002'),
     (SELECT id FROM products WHERE name = 'Samsung Galaxy S24'), 1, 799.99, 799.99),
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240126-002'),
     (SELECT id FROM products WHERE name = 'Clean Code by Robert C. Martin'), 1, 39.99, 39.99),
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240126-002'),
     (SELECT id FROM products WHERE name = 'Designing Data-Intensive Applications'), 1, 54.99, 54.99);

INSERT INTO payments (order_id, amount, payment_method, status, transaction_id)
VALUES ((SELECT id FROM orders WHERE order_number = 'ORD-20240126-002'),
        894.97, 'UPI', 'COMPLETED', 'TXN-UPI-7G8H9I0J1K2L');

-- Order 3: Alice has a pending order for a backpack
INSERT INTO orders (order_number, user_id, total_amount, status, shipping_address)
VALUES ('ORD-20240127-003',
        (SELECT id FROM users WHERE email = 'alice@example.com'),
        129.99, 'PENDING',
        '42 Maple Street, Springfield, IL 62701, USA');

INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal)
VALUES
    ((SELECT id FROM orders WHERE order_number = 'ORD-20240127-003'),
     (SELECT id FROM products WHERE name = 'Leather Laptop Backpack'), 1, 129.99, 129.99);
