-- Run ONCE on an existing database (fresh installs already get this column from laundry_management.sql)
USE laundry_management_db;
ALTER TABLE laundry_orders ADD COLUMN pickup_address VARCHAR(300) NULL AFTER delivery_address;
