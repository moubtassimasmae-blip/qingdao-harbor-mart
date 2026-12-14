-- ============================================================================
-- Qingdao Harbor Mart — procurement seed data.
-- Historical restock order book spanning the last ~60 days so the Sales
-- Overview chart and the KPI cards populate. MERGE keeps the script idempotent.
--
-- Foreign keys: t_restock_approval_history / t_return_request /
-- t_restock_order_event -> t_restock_order; t_refund_record -> t_return_request;
-- t_supplier_evaluation -> t_supplier. Rows are therefore inserted in
-- dependency order below. merchant_id / product_id reference other services'
-- databases, so they carry no local foreign key.
-- ============================================================================

-- ---------------------------------------------------------- restock orders
-- Statuses use the real lifecycle values: APPROVED / DISPATCHED / CANCELLED.
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (1, 'ORD-20261209-001', 1, 1, 10, 380.00, 3800.00, 'DISPATCHED', '8081', DATEADD('HOUR', -3,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (2, 'ORD-20261209-002', 5, 10, 8, 460.00, 3680.00, 'DISPATCHED', '8082', DATEADD('HOUR', -6,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (3, 'ORD-20261209-003', 2, 4, 20, 180.00, 3600.00, 'APPROVED',   '8081', DATEADD('HOUR', -9,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (4, 'ORD-20261208-001', 7, 2, 6, 640.00, 3840.00, 'DISPATCHED', '8081', DATEADD('HOUR', -4,  DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (5, 'ORD-20261208-002', 4, 12, 15, 150.00, 2250.00, 'DISPATCHED', '8082', DATEADD('HOUR', -8,  DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (6, 'ORD-20261208-003', 6, 19, 10, 280.00, 2800.00, 'CANCELLED',  '8081', DATEADD('HOUR', -11, DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (7, 'ORD-20261207-001', 1, 7, 12, 420.00, 5040.00, 'DISPATCHED', '8081', DATEADD('HOUR', -2,  DATEADD('DAY', -2,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (8, 'ORD-20261207-002', 8, 16, 20, 165.00, 3300.00, 'DISPATCHED', '8082', DATEADD('HOUR', -5,  DATEADD('DAY', -2,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (9, 'ORD-20261207-003', 5, 8, 9, 560.00, 5040.00, 'DISPATCHED', '8081', DATEADD('HOUR', -10, DATEADD('DAY', -2,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (10, 'ORD-20261206-001', 2, 5, 14, 220.00, 3080.00, 'DISPATCHED', '8082', DATEADD('HOUR', -3,  DATEADD('DAY', -3,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (11, 'ORD-20261206-002', 7, 13, 10, 195.00, 1950.00, 'DISPATCHED', '8081', DATEADD('HOUR', -7,  DATEADD('DAY', -3,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (12, 'ORD-20261206-003', 4, 1, 15, 380.00, 5700.00, 'DISPATCHED', '8081', DATEADD('HOUR', -13, DATEADD('DAY', -3,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (13, 'ORD-20261205-001', 6, 9, 12, 310.00, 3720.00, 'DISPATCHED', '8082', DATEADD('HOUR', -4,  DATEADD('DAY', -4,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (14, 'ORD-20261205-002', 1, 10, 10, 460.00, 4600.00, 'APPROVED',   '8081', DATEADD('HOUR', -9,  DATEADD('DAY', -4,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (15, 'ORD-20261205-003', 5, 3, 8, 450.00, 3600.00, 'DISPATCHED', '8082', DATEADD('HOUR', -14, DATEADD('DAY', -4,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (16, 'ORD-20261204-001', 3, 18, 12, 240.00, 2880.00, 'DISPATCHED', '8081', DATEADD('HOUR', -5,  DATEADD('DAY', -5,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (17, 'ORD-20261204-002', 8, 15, 10, 380.00, 3800.00, 'DISPATCHED', '8081', DATEADD('HOUR', -8,  DATEADD('DAY', -5,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (18, 'ORD-20261204-003', 5, 1, 20, 380.00, 7600.00, 'DISPATCHED', '8082', DATEADD('HOUR', -12, DATEADD('DAY', -5,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (19, 'ORD-20261203-001', 7, 11, 9, 390.00, 3510.00, 'CANCELLED',  '8081', DATEADD('HOUR', -3,  DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (20, 'ORD-20261203-002', 2, 7, 15, 420.00, 6300.00, 'DISPATCHED', '8082', DATEADD('HOUR', -6,  DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (21, 'ORD-20261203-003', 1, 4, 25, 180.00, 4500.00, 'DISPATCHED', '8081', DATEADD('HOUR', -10, DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (22, 'ORD-20261202-001', 5, 2, 10, 640.00, 6400.00, 'DISPATCHED', '8082', DATEADD('HOUR', -4,  DATEADD('DAY', -8,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (23, 'ORD-20261202-002', 6, 16, 18, 165.00, 2970.00, 'DISPATCHED', '8081', DATEADD('HOUR', -9,  DATEADD('DAY', -8,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (24, 'ORD-20261201-001', 4, 1, 12, 380.00, 4560.00, 'DISPATCHED', '8081', DATEADD('HOUR', -5,  DATEADD('DAY', -9,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (25, 'ORD-20261201-002', 7, 8, 10, 560.00, 5600.00, 'DISPATCHED', '8082', DATEADD('HOUR', -8,  DATEADD('DAY', -9,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (26, 'ORD-20261130-001', 2, 19, 14, 280.00, 3920.00, 'DISPATCHED', '8081', DATEADD('HOUR', -6,  DATEADD('DAY', -10, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (27, 'ORD-20261130-002', 8, 5, 20, 220.00, 4400.00, 'DISPATCHED', '8082', DATEADD('HOUR', -11, DATEADD('DAY', -10, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (28, 'ORD-20261129-001', 1, 12, 20, 150.00, 3000.00, 'DISPATCHED', '8081', DATEADD('HOUR', -4,  DATEADD('DAY', -11, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (29, 'ORD-20261129-002', 5, 7, 13, 420.00, 5460.00, 'DISPATCHED', '8081', DATEADD('HOUR', -9,  DATEADD('DAY', -11, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (30, 'ORD-20261128-001', 6, 3, 10, 450.00, 4500.00, 'DISPATCHED', '8082', DATEADD('HOUR', -7,  DATEADD('DAY', -12, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (31, 'ORD-20261127-001', 4, 10, 9, 460.00, 4140.00, 'DISPATCHED', '8081', DATEADD('HOUR', -5,  DATEADD('DAY', -13, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (32, 'ORD-20261126-001', 2, 18, 15, 240.00, 3600.00, 'DISPATCHED', '8082', DATEADD('HOUR', -8,  DATEADD('DAY', -14, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (33, 'ORD-20261124-001', 7, 1, 18, 380.00, 6840.00, 'DISPATCHED', '8081', DATEADD('HOUR', -6,  DATEADD('DAY', -16, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (34, 'ORD-20261122-001', 5, 8, 12, 560.00, 6720.00, 'DISPATCHED', '8082', DATEADD('HOUR', -9,  DATEADD('DAY', -18, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (35, 'ORD-20261120-001', 1, 5, 22, 220.00, 4840.00, 'DISPATCHED', '8081', DATEADD('HOUR', -4,  DATEADD('DAY', -20, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (36, 'ORD-20261118-001', 6, 9, 14, 310.00, 4340.00, 'DISPATCHED', '8082', DATEADD('HOUR', -7,  DATEADD('DAY', -22, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (37, 'ORD-20261115-001', 8, 4, 30, 180.00, 5400.00, 'DISPATCHED', '8081', DATEADD('HOUR', -5,  DATEADD('DAY', -25, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (38, 'ORD-20261112-001', 4, 2, 8, 640.00, 5120.00, 'DISPATCHED', '8082', DATEADD('HOUR', -8,  DATEADD('DAY', -28, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (39, 'ORD-20261108-001', 2, 7, 15, 420.00, 6300.00, 'DISPATCHED', '8081', DATEADD('HOUR', -6,  DATEADD('DAY', -32, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (40, 'ORD-20261105-001', 5, 3, 12, 450.00, 5400.00, 'DISPATCHED', '8082', DATEADD('HOUR', -9,  DATEADD('DAY', -36, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (41, 'ORD-20261101-001', 7, 1, 20, 380.00, 7600.00, 'DISPATCHED', '8081', DATEADD('HOUR', -5,  DATEADD('DAY', -40, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (42, 'ORD-20261027-001', 1, 8, 15, 560.00, 8400.00, 'DISPATCHED', '8082', DATEADD('HOUR', -7,  DATEADD('DAY', -45, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (43, 'ORD-20261022-001', 6, 5, 25, 220.00, 5500.00, 'DISPATCHED', '8081', DATEADD('HOUR', -4,  DATEADD('DAY', -50, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (44, 'ORD-20261017-001', 8, 10, 14, 460.00, 6440.00, 'DISPATCHED', '8082', DATEADD('HOUR', -8,  DATEADD('DAY', -55, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order (id, order_no, merchant_id, product_id, quantity, unit_price, total_amount, order_status, warehouse_node, created_at)
    KEY (id) VALUES (45, 'ORD-20261012-001', 4, 7, 16, 420.00, 6720.00, 'DISPATCHED', '8081', DATEADD('HOUR', -6,  DATEADD('DAY', -60, CURRENT_TIMESTAMP)));

-- ---------------------------------------------------------------- suppliers
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (1, 'Harbour Grains Co.', '+86 532 8899 1001', 'No.18 Port Road, Shinan, Qingdao', 'Coffee & Grains', 1);
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (2, 'Laoshan Tea Collective', '+86 532 8899 1002', 'Laoshan District, Qingdao', 'Tea', 1);
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (3, 'Jiaozhou Sugar Refinery', '+86 532 8899 1003', 'Jiaozhou Bay Industrial Park, Qingdao', 'Sugar', 1);
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (4, 'Yellow Sea Oils Ltd.', '+86 532 8899 1004', 'Huangdao District, Qingdao', 'Cooking Oil', 1);
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (5, 'Harbor Spice Traders', '+86 532 8899 1005', 'Licang Wholesale Market, Qingdao', 'Spices & Snacks', 1);
MERGE INTO t_supplier (id, name, contact_info, address, category, status)
    KEY (id) VALUES (6, 'Golden Bay Commodities', '+86 532 8899 1006', 'Free Trade Zone, Qingdao', 'General Wholesale', 0);

-- --------------------------------------------------- supplier evaluations
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (1, 1, 4.80, 'Consistent bean quality, on-time delivery.', 100, DATEADD('DAY', -40, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (2, 1, 4.60, 'Slight delay during the rainy season but good beans.', 7, DATEADD('DAY', -20, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (3, 2, 4.70, 'Excellent jasmine and matcha lots this quarter.', 100, DATEADD('DAY', -38, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (4, 2, 4.90, 'Top-grade tea, very well packed.', 5, DATEADD('DAY', -15, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (5, 3, 4.40, 'Reliable sugar supply, paper packaging a bit weak.', 100, DATEADD('DAY', -30, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (6, 4, 4.50, 'Stable oil pricing and consistent quality.', 7, DATEADD('DAY', -25, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (7, 5, 4.70, 'Great spice and snack range.', 100, DATEADD('DAY', -18, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (8, 5, 4.30, 'Occasional stock-out on cashews.', 6, DATEADD('DAY', -9, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (9, 6, 3.20, 'Inconsistent lead times, put on probation.', 100, DATEADD('DAY', -50, CURRENT_TIMESTAMP));
MERGE INTO t_supplier_evaluation (id, supplier_id, rating, review, evaluator_id, evaluated_at)
    KEY (id) VALUES (10, 4, 4.60, 'Fresh sesame oil batch delivered this quarter.', 4, DATEADD('DAY', -7, CURRENT_TIMESTAMP));

-- ------------------------------------------------------- approval history
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (1, 1, 100, 'APPROVE', 'Sufficient credit, approved.', DATEADD('HOUR', -2,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (2, 2, 100, 'APPROVE', 'Standard restock, approved.', DATEADD('HOUR', -5,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (3, 3, 101, 'APPROVE', 'Awaiting warehouse dispatch slot.', DATEADD('HOUR', -8,  DATEADD('DAY', -0,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (4, 4, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -3,  DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (5, 5, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -7,  DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (6, 6, 101, 'REJECT', 'Cancelled by buyer before dispatch.', DATEADD('HOUR', -11, DATEADD('DAY', -1,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (7, 7, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -1,  DATEADD('DAY', -2,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (8, 9, 101, 'APPROVE', 'Approved.', DATEADD('HOUR', -9,  DATEADD('DAY', -2,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (9, 12, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -12, DATEADD('DAY', -3,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (10, 14, 101, 'APPROVE', 'Pending warehouse dispatch slot.', DATEADD('HOUR', -8, DATEADD('DAY', -4,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (11, 15, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -13, DATEADD('DAY', -4,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (12, 18, 100, 'APPROVE', 'Bulk order approved under GOLD tier.', DATEADD('HOUR', -11, DATEADD('DAY', -5,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (13, 19, 101, 'REJECT', 'Cancelled by buyer before dispatch.', DATEADD('HOUR', -3,  DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (14, 20, 101, 'APPROVE', 'Approved.', DATEADD('HOUR', -5,  DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (15, 21, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -9,  DATEADD('DAY', -6,  CURRENT_TIMESTAMP)));
MERGE INTO t_restock_approval_history (id, order_id, approver_id, action, remark, created_at)
    KEY (id) VALUES (16, 24, 100, 'APPROVE', 'Approved.', DATEADD('HOUR', -4,  DATEADD('DAY', -9,  CURRENT_TIMESTAMP)));

-- ---------------------------------------------------------- return requests
MERGE INTO t_return_request (id, order_id, reason, status, created_at)
    KEY (id) VALUES (1, 7, 'Damaged packaging on arrival', 'APPROVED', DATEADD('DAY', -1,  CURRENT_TIMESTAMP));
MERGE INTO t_return_request (id, order_id, reason, status, created_at)
    KEY (id) VALUES (2, 24, 'Wrong SKU variant shipped', 'PENDING', DATEADD('DAY', -8,  CURRENT_TIMESTAMP));
MERGE INTO t_return_request (id, order_id, reason, status, created_at)
    KEY (id) VALUES (3, 33, 'Quality issue with tea leaves', 'APPROVED', DATEADD('DAY', -14, CURRENT_TIMESTAMP));
MERGE INTO t_return_request (id, order_id, reason, status, created_at)
    KEY (id) VALUES (4, 10, 'Short shipment (2 units missing)', 'REJECTED', DATEADD('DAY', -2,  CURRENT_TIMESTAMP));
MERGE INTO t_return_request (id, order_id, reason, status, created_at)
    KEY (id) VALUES (5, 28, 'Packaging crushed in transit', 'PENDING', DATEADD('DAY', -10, CURRENT_TIMESTAMP));

-- ------------------------------------------------------------ refund records
MERGE INTO t_refund_record (id, return_id, amount, status, created_at)
    KEY (id) VALUES (1, 1, 5040.00, 'COMPLETED', DATEADD('DAY', -1,  CURRENT_TIMESTAMP));
MERGE INTO t_refund_record (id, return_id, amount, status, created_at)
    KEY (id) VALUES (2, 3, 6840.00, 'COMPLETED', DATEADD('DAY', -13, CURRENT_TIMESTAMP));
MERGE INTO t_refund_record (id, return_id, amount, status, created_at)
    KEY (id) VALUES (3, 2, 4560.00, 'PENDING', DATEADD('DAY', -8,  CURRENT_TIMESTAMP));
MERGE INTO t_refund_record (id, return_id, amount, status, created_at)
    KEY (id) VALUES (4, 5, 3000.00, 'PENDING', DATEADD('DAY', -10, CURRENT_TIMESTAMP));

-- ------------------------------------------------------- order event timeline
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (1, 1, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved by finance', DATEADD('HOUR', -2, DATEADD('DAY', -0, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (2, 1, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched from Main Harbor Warehouse', DATEADD('HOUR', -3, DATEADD('DAY', -0, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (3, 2, 'CREATED_APPROVED', 'APPROVED', '8082', 'Order approved', DATEADD('HOUR', -5, DATEADD('DAY', -0, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (4, 2, 'DISPATCHED', 'DISPATCHED', '8082', 'Dispatched from Suburban Logistics Center', DATEADD('HOUR', -6, DATEADD('DAY', -0, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (5, 3, 'CREATED_APPROVED', 'APPROVED', '8081', 'Awaiting warehouse dispatch slot', DATEADD('HOUR', -8, DATEADD('DAY', -0, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (6, 4, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -3, DATEADD('DAY', -1, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (7, 4, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -4, DATEADD('DAY', -1, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (8, 5, 'CREATED_APPROVED', 'APPROVED', '8082', 'Order approved', DATEADD('HOUR', -7, DATEADD('DAY', -1, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (9, 5, 'DISPATCHED', 'DISPATCHED', '8082', 'Dispatched', DATEADD('HOUR', -8, DATEADD('DAY', -1, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (10, 6, 'CANCELLED_REFUNDED', 'CANCELLED', '8081', 'Cancelled by buyer', DATEADD('HOUR', -11, DATEADD('DAY', -1, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (11, 7, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -1, DATEADD('DAY', -2, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (12, 7, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -2, DATEADD('DAY', -2, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (13, 10, 'CREATED_APPROVED', 'APPROVED', '8082', 'Order approved', DATEADD('HOUR', -2, DATEADD('DAY', -3, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (14, 10, 'DISPATCHED', 'DISPATCHED', '8082', 'Dispatched', DATEADD('HOUR', -3, DATEADD('DAY', -3, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (15, 12, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -12, DATEADD('DAY', -3, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (16, 12, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -13, DATEADD('DAY', -3, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (17, 18, 'CREATED_APPROVED', 'APPROVED', '8082', 'Bulk order approved', DATEADD('HOUR', -11, DATEADD('DAY', -5, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (18, 18, 'DISPATCHED', 'DISPATCHED', '8082', 'Dispatched', DATEADD('HOUR', -12, DATEADD('DAY', -5, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (19, 19, 'CANCELLED_REFUNDED', 'CANCELLED', '8081', 'Cancelled by buyer', DATEADD('HOUR', -3, DATEADD('DAY', -6, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (20, 24, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -4, DATEADD('DAY', -9, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (21, 24, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -5, DATEADD('DAY', -9, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (22, 33, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -5, DATEADD('DAY', -16, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (23, 33, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -6, DATEADD('DAY', -16, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (24, 37, 'CREATED_APPROVED', 'APPROVED', '8081', 'Order approved', DATEADD('HOUR', -4, DATEADD('DAY', -25, CURRENT_TIMESTAMP)));
MERGE INTO t_restock_order_event (id, order_id, event_type, order_status, warehouse_node, detail, created_at)
    KEY (id) VALUES (25, 37, 'DISPATCHED', 'DISPATCHED', '8081', 'Dispatched', DATEADD('HOUR', -5, DATEADD('DAY', -25, CURRENT_TIMESTAMP)));
