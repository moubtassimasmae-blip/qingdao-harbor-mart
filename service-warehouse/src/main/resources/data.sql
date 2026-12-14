-- ============================================================================
-- Qingdao Harbor Mart — warehouse catalogue + multi-warehouse stock seed data.
-- MERGE keeps the script idempotent across restarts.
-- ============================================================================

-- ------------------------------------------------------------------ products
-- Coffee
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (1, 'SKU-1001', 'Organic Roast Coffee Beans 10kg', 380.00, 5, 200);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (2, 'SKU-1002', 'Arabica Green Coffee Beans 20kg', 640.00, 5, 120);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (10, 'SKU-1010', 'Espresso Blend Coffee Beans 12kg', 460.00, 5, 210);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (20, 'SKU-1020', 'Decaf Roast Coffee Beans 8kg', 410.00, 5, 18);

-- Tea
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (3, 'SKU-1003', 'Premium Tea Leaves 15kg', 450.00, 5, 80);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (8, 'SKU-1008', 'Matcha Green Tea Powder 10kg', 560.00, 5, 90);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (9, 'SKU-1009', 'Dried Mint Leaves 12kg', 310.00, 5, 140);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (11, 'SKU-1011', 'Jasmine Green Tea 12kg', 390.00, 5, 45);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (17, 'SKU-1017', 'Ceremonial Matcha Powder 5kg', 690.00, 5, 34);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (19, 'SKU-1019', 'Chrysanthemum Tea 10kg', 280.00, 5, 96);

-- Sugar / sweeteners
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (4, 'SKU-1004', 'Bulk Refined Sugar 25kg', 180.00, 10, 300);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (12, 'SKU-1012', 'Brown Rock Sugar 20kg', 150.00, 10, 260);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (16, 'SKU-1016', 'Icing Sugar 25kg', 165.00, 10, 190);

-- Cooking oil
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (5, 'SKU-1005', 'Palm Cooking Oil 20L', 220.00, 10, 150);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (13, 'SKU-1013', 'Rapeseed Cooking Oil 20L', 195.00, 10, 175);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (18, 'SKU-1018', 'Sesame Cooking Oil 20L', 240.00, 10, 130);

-- Snacks / cocoa
-- Intentionally out of stock (0) to exercise the stock check.
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (14, 'SKU-1014', 'Sea Salted Cashew Nuts 6kg', 140.00, 5, 0);
-- Intentionally low stock (3 < min order qty 5) to exercise the stock check.
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (6, 'SKU-1006', 'Roasted Peanut Snack 5kg', 95.00, 5, 3);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (7, 'SKU-1007', 'Cocoa Powder 25kg', 420.00, 5, 160);
MERGE INTO t_warehouse_product (id, sku_code, product_name, wholesale_price, min_order_qty, available_stock)
    KEY (id)
    VALUES (15, 'SKU-1015', 'Dark Cocoa Nibs 20kg', 380.00, 5, 68);

-- ------------------------------------------------------------------- warehouses
-- Node A / B map to the two load-balanced warehouse instances (ports 8081 / 8082).
MERGE INTO t_warehouse (id, name, location, status)
    KEY (id)
    VALUES (1, 'Main Harbor Warehouse', 'Qingdao Port Area', 1);
MERGE INTO t_warehouse (id, name, location, status)
    KEY (id)
    VALUES (2, 'Suburban Logistics Center', 'North District 5', 1);

-- --------------------------------------------------------- per-warehouse stock
-- quantity across both nodes sums to each product's available_stock.
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (1, 1, 1, 150, 20);   -- SKU-1001 -> 200
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (2, 2, 1, 50, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (3, 1, 2, 80, 10);    -- SKU-1002 -> 120
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (4, 2, 2, 40, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (5, 1, 3, 60, 5);     -- SKU-1003 -> 80
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (6, 2, 3, 20, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (7, 1, 4, 200, 0);    -- SKU-1004 -> 300
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (8, 2, 4, 100, 15);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (9, 1, 5, 100, 0);    -- SKU-1005 -> 150
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (10, 2, 5, 50, 10);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (11, 1, 6, 3, 0);     -- SKU-1006 -> 3 (low)
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (12, 1, 7, 110, 0);   -- SKU-1007 -> 160
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (13, 2, 7, 50, 5);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (14, 1, 8, 60, 0);    -- SKU-1008 -> 90
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (15, 2, 8, 30, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (16, 1, 9, 90, 0);    -- SKU-1009 -> 140
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (17, 2, 9, 50, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (18, 1, 10, 140, 0);  -- SKU-1010 -> 210
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (19, 2, 10, 70, 10);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (20, 1, 11, 45, 0);   -- SKU-1011 -> 45 (low)
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (21, 1, 12, 170, 0);  -- SKU-1012 -> 260
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (22, 2, 12, 90, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (23, 1, 13, 120, 0);  -- SKU-1013 -> 175
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (24, 2, 13, 55, 5);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (25, 1, 14, 0, 0);    -- SKU-1014 -> 0 (out)
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (26, 1, 15, 48, 0);   -- SKU-1015 -> 68
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (27, 2, 15, 20, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (28, 1, 16, 130, 0);  -- SKU-1016 -> 190
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (29, 2, 16, 60, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (30, 1, 17, 34, 0);   -- SKU-1017 -> 34 (low)
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (31, 1, 18, 90, 0);   -- SKU-1018 -> 130
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (32, 2, 18, 40, 0);
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (33, 1, 19, 66, 0);   -- SKU-1019 -> 96
MERGE INTO t_stock (id, warehouse_id, product_id, quantity, reserved_quantity) KEY (id) VALUES (34, 2, 19, 30, 0);

-- ---------------------------------------------------------- stock transfers
MERGE INTO t_stock_transfer (id, from_warehouse_id, to_warehouse_id, product_id, quantity, status)
    KEY (id) VALUES (1, 2, 1, 1, 10, 'COMPLETED');
MERGE INTO t_stock_transfer (id, from_warehouse_id, to_warehouse_id, product_id, quantity, status)
    KEY (id) VALUES (2, 1, 2, 4, 25, 'COMPLETED');
MERGE INTO t_stock_transfer (id, from_warehouse_id, to_warehouse_id, product_id, quantity, status)
    KEY (id) VALUES (3, 1, 2, 7, 15, 'PENDING');
MERGE INTO t_stock_transfer (id, from_warehouse_id, to_warehouse_id, product_id, quantity, status)
    KEY (id) VALUES (4, 2, 1, 10, 20, 'COMPLETED');
