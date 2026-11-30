-- Clever Cloud MySQL Initial Setup

-- Laundry Management System - MySQL 8.0+
-- Demo login password for every sample account: password


CREATE TABLE users (
    user_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    role ENUM('ADMINISTRATOR','RECEPTIONIST','LAUNDRY_STAFF','INVENTORY_MANAGER','DELIVERY_COORDINATOR','CUSTOMER') NOT NULL,
    status ENUM('ACTIVE','INACTIVE','LOCKED') NOT NULL DEFAULT 'ACTIVE',
    customer_id BIGINT UNSIGNED NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login DATETIME NULL,
    CONSTRAINT uq_users_email UNIQUE (email),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB;

CREATE TABLE customers (
    customer_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    customer_code VARCHAR(20) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    address VARCHAR(300) NOT NULL,
    account_status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    registration_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id BIGINT UNSIGNED NULL,
    CONSTRAINT uq_customers_code UNIQUE (customer_code),
    CONSTRAINT uq_customers_email UNIQUE (email),
    CONSTRAINT uq_customers_phone UNIQUE (phone),
    CONSTRAINT uq_customers_user UNIQUE (user_id),
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL,
    INDEX idx_customers_name (full_name),
    INDEX idx_customers_status (account_status)
) ENGINE=InnoDB;

ALTER TABLE users
    ADD CONSTRAINT uq_users_customer UNIQUE (customer_id),
    ADD CONSTRAINT fk_users_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id) ON DELETE SET NULL;

CREATE TABLE services (
    service_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    default_price DECIMAL(10,2) NOT NULL,
    status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_services_name UNIQUE (service_name),
    CONSTRAINT chk_services_price CHECK (default_price >= 0)
) ENGINE=InnoDB;

CREATE TABLE laundry_orders (
    order_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(25) NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    fulfillment_method ENUM('PICKUP','DELIVERY') NOT NULL DEFAULT 'PICKUP',
    delivery_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    delivery_address VARCHAR(300) NULL,
    pickup_address VARCHAR(300) NULL,
    status ENUM('RECEIVED','WASHING','PROCESSING','READY','COMPLETED','DELIVERED','CANCELLED') NOT NULL DEFAULT 'RECEIVED',
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    received_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expected_completion_date DATE NOT NULL,
    delivery_date DATE NULL,
    notes VARCHAR(500) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_orders_number UNIQUE (order_number),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT fk_orders_creator FOREIGN KEY (created_by) REFERENCES users(user_id),
    CONSTRAINT chk_orders_total CHECK (total_amount >= 0),
    INDEX idx_orders_customer_date (customer_id, received_at),
    INDEX idx_orders_status_date (status, received_at),
    INDEX idx_orders_expected (expected_completion_date)
) ENGINE=InnoDB;

CREATE TABLE order_items (
    order_item_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT UNSIGNED NOT NULL,
    service_id BIGINT UNSIGNED NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    quantity INT UNSIGNED NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(12,2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES laundry_orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_service FOREIGN KEY (service_id) REFERENCES services(service_id),
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_order_items_price CHECK (unit_price >= 0),
    INDEX idx_order_items_order (order_id),
    INDEX idx_order_items_service (service_id)
) ENGINE=InnoDB;

CREATE TABLE inventory_items (
    inventory_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    inventory_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    quantity DECIMAL(12,2) NOT NULL DEFAULT 0,
    unit VARCHAR(30) NOT NULL,
    reorder_level DECIMAL(12,2) NOT NULL DEFAULT 0,
    unit_price DECIMAL(10,2) NOT NULL DEFAULT 0,
    supplier VARCHAR(150) NULL,
    last_updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_inventory_code UNIQUE (inventory_code),
    CONSTRAINT chk_inventory_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_inventory_reorder CHECK (reorder_level >= 0),
    CONSTRAINT chk_inventory_price CHECK (unit_price >= 0),
    INDEX idx_inventory_name (item_name),
    INDEX idx_inventory_category_status (category, status)
) ENGINE=InnoDB;

CREATE TABLE inventory_transactions (
    transaction_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    inventory_id BIGINT UNSIGNED NOT NULL,
    order_id BIGINT UNSIGNED NULL,
    transaction_type ENUM('STOCK_IN','USAGE','ADJUSTMENT') NOT NULL,
    quantity DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    notes VARCHAR(300) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_inventory_tx_item FOREIGN KEY (inventory_id) REFERENCES inventory_items(inventory_id),
    CONSTRAINT fk_inventory_tx_order FOREIGN KEY (order_id) REFERENCES laundry_orders(order_id) ON DELETE SET NULL,
    CONSTRAINT fk_inventory_tx_user FOREIGN KEY (created_by) REFERENCES users(user_id),
    CONSTRAINT chk_inventory_tx_quantity CHECK (quantity > 0),
    CONSTRAINT chk_inventory_tx_balance CHECK (balance_after >= 0),
    INDEX idx_inventory_tx_item_date (inventory_id, created_at),
    INDEX idx_inventory_tx_order (order_id)
) ENGINE=InnoDB;

CREATE TABLE pickup_delivery (
    pickup_delivery_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT UNSIGNED NOT NULL,
    order_id BIGINT UNSIGNED NOT NULL,
    pickup_at DATETIME NULL,
    delivery_at DATETIME NULL,
    pickup_address VARCHAR(300) NOT NULL,
    delivery_address VARCHAR(300) NOT NULL,
    requested_by_user_id BIGINT UNSIGNED NOT NULL,
    coordinator_id BIGINT UNSIGNED NULL,
    status ENUM('REQUESTED','SCHEDULED','PICKED_UP','PROCESSING','OUT_FOR_DELIVERY','DELIVERED','CANCELLED') NOT NULL DEFAULT 'REQUESTED',
    notes VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_pickup_delivery_order UNIQUE (order_id),
    CONSTRAINT fk_delivery_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES laundry_orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_delivery_requester FOREIGN KEY (requested_by_user_id) REFERENCES users(user_id),
    CONSTRAINT fk_delivery_coordinator FOREIGN KEY (coordinator_id) REFERENCES users(user_id) ON DELETE SET NULL,
    INDEX idx_delivery_status_pickup (status, pickup_at),
    INDEX idx_delivery_customer (customer_id)
) ENGINE=InnoDB;

CREATE TABLE feedback_reviews (
    feedback_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT UNSIGNED NOT NULL,
    order_id BIGINT UNSIGNED NOT NULL,
    rating TINYINT UNSIGNED NOT NULL,
    comment VARCHAR(1000) NOT NULL,
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    moderation_status ENUM('PENDING','APPROVED','HIDDEN') NOT NULL DEFAULT 'PENDING',
    admin_response VARCHAR(1000) NULL,
    CONSTRAINT uq_feedback_order UNIQUE (order_id),
    CONSTRAINT fk_feedback_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT fk_feedback_order FOREIGN KEY (order_id) REFERENCES laundry_orders(order_id) ON DELETE CASCADE,
    CONSTRAINT chk_feedback_rating CHECK (rating BETWEEN 1 AND 5),
    INDEX idx_feedback_customer_date (customer_id, submitted_at),
    INDEX idx_feedback_moderation_rating (moderation_status, rating)
) ENGINE=InnoDB;

-- Every demo user password is the BCrypt-hashed value of: password
INSERT INTO users (user_id, full_name, email, password_hash, role, status) VALUES
(1, 'System Administrator', 'admin@laundry.lk', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'ADMINISTRATOR', 'ACTIVE'),
(2, 'Nimali Perera', 'reception@laundry.lk', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'RECEPTIONIST', 'ACTIVE'),
(3, 'Kamal Silva', 'laundry.staff@laundry.lk', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'LAUNDRY_STAFF', 'ACTIVE'),
(4, 'Farah Nazeer', 'inventory@laundry.lk', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'INVENTORY_MANAGER', 'ACTIVE'),
(5, 'Ravi Kumar', 'delivery@laundry.lk', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'DELIVERY_COORDINATOR', 'ACTIVE'),
(6, 'Ayesha Fernando', 'ayesha@example.com', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'CUSTOMER', 'ACTIVE'),
(7, 'Dinesh Raj', 'dinesh@example.com', '$2a$10$5WFo.fLzPfP6md4YWwH6E.pOssH75sEfc4RRUW6XjH5moeoJ5u8Hy', 'CUSTOMER', 'ACTIVE');

INSERT INTO customers (customer_id, customer_code, full_name, email, phone, address, user_id) VALUES
(1, 'CUS-00001', 'Ayesha Fernando', 'ayesha@example.com', '0771234567', '14 Galle Road, Colombo 03', 6),
(2, 'CUS-00002', 'Dinesh Raj', 'dinesh@example.com', '0757654321', '21 Main Street, Kalmunai', 7),
(3, 'CUS-00003', 'Tharushi Jayasinghe', 'tharushi@example.com', '0712223344', '8 Lake View, Kandy', NULL);

UPDATE users SET customer_id = 1 WHERE user_id = 6;
UPDATE users SET customer_id = 2 WHERE user_id = 7;

INSERT INTO services (service_id, service_name, description, default_price) VALUES
(1, 'Washing', 'Standard machine wash', 250.00),
(2, 'Dry Cleaning', 'Professional dry-cleaning service', 550.00),
(3, 'Ironing', 'Steam ironing per item', 120.00),
(4, 'Folding', 'Neat folding per item', 60.00),
(5, 'Express Service', 'Priority 24-hour service', 800.00);

INSERT INTO laundry_orders (order_id, order_number, customer_id, status, total_amount, received_at, expected_completion_date, delivery_date, notes, created_by) VALUES
(1, 'ORD-202608-0001', 1, 'DELIVERED', 740.00, '2026-08-04 09:30:00', '2026-08-06', '2026-08-06', 'Handle white shirts carefully', 2),
(2, 'ORD-202608-0002', 2, 'PROCESSING', 1100.00, '2026-08-29 10:15:00', '2026-09-02', NULL, 'Dry-clean both suits', 2),
(3, 'ORD-202609-0003', 1, 'READY', 980.00, '2026-09-01 08:45:00', '2026-09-03', NULL, 'Call before delivery', 2);

INSERT INTO order_items (order_id, service_id, item_name, quantity, unit_price) VALUES
(1, 1, 'Shirt', 2, 250.00),
(1, 3, 'Shirt', 2, 120.00),
(2, 2, 'Suit', 2, 550.00),
(3, 1, 'Bedsheet', 2, 250.00),
(3, 3, 'Dress', 4, 120.00);

INSERT INTO inventory_items (inventory_id, inventory_code, item_name, category, quantity, unit, reorder_level, unit_price, supplier) VALUES
(1, 'INV-00001', 'Liquid Detergent', 'Cleaning Chemical', 18.50, 'Litres', 10.00, 690.00, 'Clean Lanka Suppliers'),
(2, 'INV-00002', 'Fabric Softener', 'Cleaning Chemical', 7.00, 'Litres', 8.00, 780.00, 'Clean Lanka Suppliers'),
(3, 'INV-00003', 'Garment Bags', 'Packaging', 120.00, 'Pieces', 40.00, 28.00, 'Metro Packaging'),
(4, 'INV-00004', 'Stain Remover', 'Cleaning Chemical', 3.50, 'Litres', 5.00, 920.00, 'Care Chemicals'),
(5, 'INV-00005', 'Hangers', 'Packaging', 75.00, 'Pieces', 30.00, 45.00, 'Metro Packaging');

INSERT INTO inventory_transactions (inventory_id, order_id, transaction_type, quantity, balance_after, notes, created_by, created_at) VALUES
(1, NULL, 'STOCK_IN', 20.00, 20.00, 'Opening stock', 4, '2026-08-01 08:00:00'),
(1, 2, 'USAGE', 1.50, 18.50, 'Used for suits', 4, '2026-08-30 12:00:00'),
(2, NULL, 'STOCK_IN', 7.00, 7.00, 'Opening stock', 4, '2026-08-01 08:05:00');

INSERT INTO pickup_delivery (pickup_delivery_id, customer_id, order_id, pickup_at, delivery_at, pickup_address, delivery_address, requested_by_user_id, coordinator_id, status, notes) VALUES
(1, 1, 1, '2026-08-04 08:30:00', '2026-08-06 16:00:00', '14 Galle Road, Colombo 03', '14 Galle Road, Colombo 03', 6, 5, 'DELIVERED', 'Delivered to customer'),
(2, 2, 2, '2026-08-29 09:00:00', '2026-09-02 17:00:00', '21 Main Street, Kalmunai', '21 Main Street, Kalmunai', 7, 5, 'PROCESSING', 'Delivery after 4 PM'),
(3, 1, 3, '2026-09-01 08:00:00', '2026-09-03 15:30:00', '14 Galle Road, Colombo 03', '14 Galle Road, Colombo 03', 6, 5, 'SCHEDULED', 'Telephone before arriving');

INSERT INTO feedback_reviews (feedback_id, customer_id, order_id, rating, comment, submitted_at, moderation_status, admin_response) VALUES
(1, 1, 1, 5, 'Clean clothes, careful packing and delivery on time.', '2026-08-06 19:10:00', 'APPROVED', 'Thank you for choosing us!');


-- Reports & Analytics data layer
CREATE TABLE saved_reports (
    report_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    order_status VARCHAR(20) NOT NULL DEFAULT '',
    notes VARCHAR(2000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_report_dates CHECK (to_date >= from_date),
    CONSTRAINT chk_report_status CHECK (order_status IN ('','RECEIVED','WASHING','PROCESSING','READY','COMPLETED','DELIVERED','CANCELLED')),
    INDEX idx_saved_reports_updated (updated_at)
) ENGINE=InnoDB;

DROP VIEW IF EXISTS vw_monthly_revenue;
CREATE VIEW vw_monthly_revenue AS
SELECT DATE_FORMAT(received_at,'%Y-%m') AS revenue_month,
       COALESCE(SUM(total_amount),0) AS revenue
FROM laundry_orders
WHERE status IN ('COMPLETED','DELIVERED')
GROUP BY DATE_FORMAT(received_at,'%Y-%m');

DROP VIEW IF EXISTS vw_service_usage;
CREATE VIEW vw_service_usage AS
SELECT DATE(o.received_at) AS order_date,
       s.service_name,
       SUM(oi.quantity) AS quantity
FROM order_items oi
JOIN services s ON s.service_id=oi.service_id
JOIN laundry_orders o ON o.order_id=oi.order_id
WHERE o.status <> 'CANCELLED'
GROUP BY DATE(o.received_at), s.service_id, s.service_name;

DROP VIEW IF EXISTS vw_inventory_usage;
CREATE VIEW vw_inventory_usage AS
SELECT DATE(t.created_at) AS usage_date,
       i.item_name,
       SUM(t.quantity) AS quantity_used
FROM inventory_transactions t
JOIN inventory_items i ON i.inventory_id=t.inventory_id
WHERE t.transaction_type='USAGE'
GROUP BY DATE(t.created_at), i.inventory_id, i.item_name;

DROP VIEW IF EXISTS vw_delivery_performance;
CREATE VIEW vw_delivery_performance AS
SELECT DATE(created_at) AS request_date,
       status,
       CASE
           WHEN status='DELIVERED' AND delivery_at IS NOT NULL AND updated_at <= delivery_at THEN 'DELIVERED_ON_TIME'
           WHEN status='DELIVERED' THEN 'DELIVERED_LATE'
           WHEN status='CANCELLED' THEN 'CANCELLED'
           ELSE 'IN_PROGRESS'
       END AS performance
FROM pickup_delivery;

-- Saved Reports & Updates
-- Reports, Analytics and customer-requested delivery migration
-- Run this once on an existing laundry_management_db.

-- Legacy rows without a linked customer login remain NULL; new application requests always record the requester.

CREATE TABLE IF NOT EXISTS saved_reports (
    report_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    order_status VARCHAR(20) NOT NULL DEFAULT '',
    notes VARCHAR(2000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_report_dates CHECK (to_date >= from_date),
    CONSTRAINT chk_report_status CHECK (order_status IN ('','RECEIVED','WASHING','PROCESSING','READY','COMPLETED','DELIVERED','CANCELLED')),
    INDEX idx_saved_reports_updated (updated_at)
) ENGINE=InnoDB;

DROP VIEW IF EXISTS vw_monthly_revenue;
CREATE VIEW vw_monthly_revenue AS
SELECT DATE_FORMAT(received_at,'%Y-%m') AS revenue_month, COALESCE(SUM(total_amount),0) AS revenue
FROM laundry_orders WHERE status IN ('COMPLETED','DELIVERED')
GROUP BY DATE_FORMAT(received_at,'%Y-%m');

DROP VIEW IF EXISTS vw_service_usage;
CREATE VIEW vw_service_usage AS
SELECT DATE(o.received_at) AS order_date, s.service_name, SUM(oi.quantity) AS quantity
FROM order_items oi JOIN services s ON s.service_id=oi.service_id JOIN laundry_orders o ON o.order_id=oi.order_id
WHERE o.status <> 'CANCELLED'
GROUP BY DATE(o.received_at), s.service_id, s.service_name;

DROP VIEW IF EXISTS vw_inventory_usage;
CREATE VIEW vw_inventory_usage AS
SELECT DATE(t.created_at) AS usage_date, i.item_name, SUM(t.quantity) AS quantity_used
FROM inventory_transactions t JOIN inventory_items i ON i.inventory_id=t.inventory_id
WHERE t.transaction_type='USAGE'
GROUP BY DATE(t.created_at), i.inventory_id, i.item_name;

DROP VIEW IF EXISTS vw_delivery_performance;
CREATE VIEW vw_delivery_performance AS
SELECT DATE(created_at) AS request_date, status,
CASE
 WHEN status='DELIVERED' AND delivery_at IS NOT NULL AND updated_at <= delivery_at THEN 'DELIVERED_ON_TIME'
 WHEN status='DELIVERED' THEN 'DELIVERED_LATE'
 WHEN status='CANCELLED' THEN 'CANCELLED'
 ELSE 'IN_PROGRESS'
END AS performance
FROM pickup_delivery;
