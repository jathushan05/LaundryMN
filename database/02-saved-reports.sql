-- Reports, Analytics and customer-requested delivery migration
-- Run this once on an existing laundry_management_db.
USE laundry_management_db;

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
