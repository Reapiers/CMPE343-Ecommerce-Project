-- CMPE 343 Terminal-Based E-Commerce Application
-- Seed Dataset: 45 Products across 3 Categories (15 per category)
-- Demo VAT: Home and Furniture 10%; Stationery and Office and Electronics 20%.
--
-- IMPORTANT:
-- Do NOT store plain-text passwords in SQL. Run the Java application (Main) once
-- before executing this script so AuthService.seedDefaultUsers() creates the
-- mandatory test accounts ('cust', 'sell', 'admin') with PBKDF2-hashed passwords.

SET NAMES utf8mb4;
USE ecommerce_db;

SET @seller_id = (SELECT user_id FROM users WHERE username = 'sell' LIMIT 1);

-- ============================================================================
-- 1. HOME_AND_FURNITURE (15 products)
-- ============================================================================
INSERT INTO products (seller_id, name, category, price, condition_type, vat_rate, stock_quantity, avg_rating) VALUES
(@seller_id, 'Ergonomic Office Chair', 'HOME_AND_FURNITURE', 249.99, 'NEW', 10.00, 18, 4.85),
(@seller_id, 'Oak Study Desk', 'HOME_AND_FURNITURE', 329.50, 'NEW', 10.00, 10, 4.72),
(@seller_id, 'Stainless Steel Kettle', 'HOME_AND_FURNITURE', 44.90, 'NEW', 10.00, 35, 4.55),
(@seller_id, 'Minimalist Bookshelf 5-Tier', 'HOME_AND_FURNITURE', 159.00, 'NEW', 10.00, 14, 4.40),
(@seller_id, 'Velvet Accent Armchair', 'HOME_AND_FURNITURE', 185.00, 'SECOND_HAND', 10.00, 4, 4.15),
(@seller_id, 'Bamboo Laptop Bed Tray', 'HOME_AND_FURNITURE', 34.50, 'NEW', 10.00, 40, 4.63),
(@seller_id, 'Ceramic Pour-Over Coffee Set', 'HOME_AND_FURNITURE', 39.99, 'NEW', 10.00, 26, 4.78),
(@seller_id, 'Memory Foam Lumbar Cushion', 'HOME_AND_FURNITURE', 28.00, 'NEW', 10.00, 50, 4.48),
(@seller_id, 'Solid Pine Coffee Table', 'HOME_AND_FURNITURE', 110.00, 'SECOND_HAND', 10.00, 3, 3.92),
(@seller_id, 'Adjustable Standing Desk Frame', 'HOME_AND_FURNITURE', 389.00, 'NEW', 10.00, 9, 4.91),
(@seller_id, 'Nordic Table Lamp Matte Black', 'HOME_AND_FURNITURE', 54.00, 'NEW', 10.00, 22, 4.35),
(@seller_id, 'Woven Cotton Throw Blanket', 'HOME_AND_FURNITURE', 32.75, 'NEW', 10.00, 30, 4.60),
(@seller_id, 'Cast Iron Dutch Oven 5L', 'HOME_AND_FURNITURE', 89.99, 'SECOND_HAND', 10.00, 6, 4.80),
(@seller_id, 'Glass Storage Jar Set 6-Pack', 'HOME_AND_FURNITURE', 26.50, 'NEW', 10.00, 45, 4.25),
(@seller_id, 'Foldable Wooden Dining Chair', 'HOME_AND_FURNITURE', 42.00, 'SECOND_HAND', 10.00, 8, 3.75);

-- ============================================================================
-- 2. STATIONERY_AND_OFFICE (15 products)
-- ============================================================================
INSERT INTO products (seller_id, name, category, price, condition_type, vat_rate, stock_quantity, avg_rating) VALUES
(@seller_id, 'Leather Hardcover Notebook A5', 'STATIONERY_AND_OFFICE', 19.99, 'NEW', 20.00, 60, 4.88),
(@seller_id, 'Fountain Pen Fine Nib Set', 'STATIONERY_AND_OFFICE', 36.50, 'NEW', 20.00, 25, 4.74),
(@seller_id, 'Magnetic Glass Whiteboard 90x60', 'STATIONERY_AND_OFFICE', 68.00, 'NEW', 20.00, 12, 4.52),
(@seller_id, 'Desk Organizer Mesh Caddy', 'STATIONERY_AND_OFFICE', 16.90, 'NEW', 20.00, 42, 4.30),
(@seller_id, 'Heavy Duty Paper Shredder', 'STATIONERY_AND_OFFICE', 95.00, 'SECOND_HAND', 20.00, 5, 4.05),
(@seller_id, 'Pastel Sticky Notes Value Pack', 'STATIONERY_AND_OFFICE', 9.50, 'NEW', 20.00, 90, 4.65),
(@seller_id, 'Precision Drafting Compass Kit', 'STATIONERY_AND_OFFICE', 24.99, 'NEW', 20.00, 28, 4.44),
(@seller_id, 'Recycled Copy Paper 500 Sheets', 'STATIONERY_AND_OFFICE', 11.25, 'NEW', 20.00, 120, 4.20),
(@seller_id, 'Executive Brass Pen Holder', 'STATIONERY_AND_OFFICE', 21.00, 'SECOND_HAND', 20.00, 7, 3.85),
(@seller_id, 'Dual-Tip Brush Marker Set 24pc', 'STATIONERY_AND_OFFICE', 29.90, 'NEW', 20.00, 34, 4.90),
(@seller_id, 'A4 Laminating Machine Pro', 'STATIONERY_AND_OFFICE', 49.00, 'SECOND_HAND', 20.00, 6, 4.12),
(@seller_id, 'Ergonomic Gel Wrist Rest Pad', 'STATIONERY_AND_OFFICE', 14.50, 'NEW', 20.00, 55, 4.58),
(@seller_id, 'Accordion Expanding File Folder', 'STATIONERY_AND_OFFICE', 13.75, 'NEW', 20.00, 48, 4.38),
(@seller_id, 'Mechanical Pencil 0.5mm Titanium', 'STATIONERY_AND_OFFICE', 18.40, 'NEW', 20.00, 38, 4.79),
(@seller_id, 'Wooden Perpetual Desk Calendar', 'STATIONERY_AND_OFFICE', 15.00, 'SECOND_HAND', 20.00, 9, 3.65);

-- ============================================================================
-- 3. ELECTRONICS (15 products)
-- ============================================================================
INSERT INTO products (seller_id, name, category, price, condition_type, vat_rate, stock_quantity, avg_rating) VALUES
(@seller_id, 'Noise-Cancelling Wireless Headphones', 'ELECTRONICS', 219.99, 'NEW', 20.00, 20, 4.92),
(@seller_id, 'Mechanical Gaming Keyboard RGB', 'ELECTRONICS', 119.50, 'NEW', 20.00, 24, 4.81),
(@seller_id, '27-Inch 4K IPS Monitor', 'ELECTRONICS', 349.00, 'NEW', 20.00, 11, 4.86),
(@seller_id, 'USB-C Multiport Hub 7-in-1', 'ELECTRONICS', 39.90, 'NEW', 20.00, 45, 4.62),
(@seller_id, 'Wireless Ergonomic Vertical Mouse', 'ELECTRONICS', 46.00, 'NEW', 20.00, 32, 4.49),
(@seller_id, 'Portable SSD 1TB NVMe', 'ELECTRONICS', 99.99, 'NEW', 20.00, 27, 4.94),
(@seller_id, 'Bluetooth Portable Speaker Waterproof', 'ELECTRONICS', 64.50, 'SECOND_HAND', 20.00, 7, 4.33),
(@seller_id, '1080p Full HD Webcam with Mic', 'ELECTRONICS', 52.00, 'NEW', 20.00, 29, 4.42),
(@seller_id, 'Smart Wi-Fi LED Desk Light Bar', 'ELECTRONICS', 44.00, 'NEW', 20.00, 19, 4.68),
(@seller_id, 'E-Reader 6-Inch Backlit Display', 'ELECTRONICS', 89.00, 'SECOND_HAND', 20.00, 5, 4.54),
(@seller_id, '65W GaN Fast Wall Charger', 'ELECTRONICS', 34.99, 'NEW', 20.00, 50, 4.76),
(@seller_id, '20000mAh Power Bank PD', 'ELECTRONICS', 49.90, 'NEW', 20.00, 36, 4.70),
(@seller_id, 'Compact Laser Printer Wi-Fi', 'ELECTRONICS', 135.00, 'SECOND_HAND', 20.00, 4, 3.88),
(@seller_id, 'Condenser USB Studio Microphone', 'ELECTRONICS', 74.99, 'NEW', 20.00, 16, 4.59),
(@seller_id, 'Refurbished Dual-Band Wi-Fi 6 Router', 'ELECTRONICS', 58.00, 'SECOND_HAND', 20.00, 8, 3.60);

-- Verification check
SELECT category, COUNT(*) AS product_count
FROM products
GROUP BY category;