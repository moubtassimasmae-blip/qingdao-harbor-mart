-- ============================================================================
-- Qingdao Harbor Mart — merchant / buyer seed data
-- Merchants 1-8 are wholesale buyers on the platform (they appear as the
-- "customers" in the live order book). MERGE keeps the script idempotent.
-- ============================================================================

-- Seed merchants
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (1, 'owner_alex', '123456', 'Qingdao Harbor Mart', 'GOLD', 50000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (2, 'owner_bella', '123456', 'Riverside Bulk Store', 'SILVER', 20000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (3, 'owner_chris', '123456', 'Frozen Harbor Wholesale', 'SILVER', 0.00, 0);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (4, 'owner_dana', '123456', 'Golden Coast Trading', 'GOLD', 15000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (5, 'owner_evan', '123456', 'Bayside Coffee Supply', 'UNLIMITED PRO', 85000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (6, 'owner_fiona', '123456', 'Lighthouse Grocers', 'SILVER', 12000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (7, 'owner_george', '123456', 'Old Town Provisions', 'GOLD', 30000.00, 1);
MERGE INTO t_merchant (id, username, password, store_name, tier, credit_balance, status)
    KEY (id)
    VALUES (8, 'owner_hana', '123456', 'Seaview Foods Co.', 'SILVER', 9000.00, 1);

-- Roles
MERGE INTO t_role (id, role_name, description) KEY (id) VALUES (1, 'ROLE_ADMIN', 'Platform Administrator');
MERGE INTO t_role (id, role_name, description) KEY (id) VALUES (2, 'ROLE_MERCHANT', 'Store Owner');
MERGE INTO t_role (id, role_name, description) KEY (id) VALUES (3, 'ROLE_FINANCE', 'Finance / Billing Operator');
MERGE INTO t_role (id, role_name, description) KEY (id) VALUES (4, 'ROLE_WAREHOUSE', 'Warehouse Operator');

-- Users
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (1, 'owner_alex', '123456', 'alex@harbormart.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (2, 'owner_bella', '123456', 'bella@riverside.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (3, 'owner_chris', '123456', 'chris@frozenharbor.cn', 0);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (4, 'owner_dana', '123456', 'dana@goldencoast.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (5, 'owner_evan', '123456', 'evan@baysidecoffee.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (6, 'owner_fiona', '123456', 'fiona@lighthouse.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (7, 'owner_george', '123456', 'george@oldtown.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (8, 'owner_hana', '123456', 'hana@seaview.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (100, 'admin', '123456', 'admin@harbormart.cn', 1);
MERGE INTO t_user (id, username, password, email, status) KEY (id) VALUES (101, 'finance01', '123456', 'finance@harbormart.cn', 1);

-- User-Role links
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (1, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (2, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (3, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (4, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (5, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (6, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (7, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (8, 2);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (100, 1);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (100, 3);
MERGE INTO t_user_role (user_id, role_id) KEY (user_id, role_id) VALUES (101, 3);

-- Loyalty points
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (1, 1, 2500);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (2, 2, 800);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (3, 3, 0);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (4, 4, 1650);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (5, 5, 12000);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (6, 6, 640);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (7, 7, 3200);
MERGE INTO t_loyalty_point (id, merchant_id, points) KEY (id) VALUES (8, 8, 410);

-- Credit history (top-ups, deduction settlements, refunds)
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (1, 1, 50000.00, 'TOPUP', 'Opening balance top-up via Alipay');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (2, 1, 2400.00, 'DEDUCT', 'Restock settlement for ORD batch #1');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (3, 1, 380.00, 'REFUND', 'Refund for returned order (damaged packaging)');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (4, 2, 20000.00, 'TOPUP', 'Opening balance top-up via WeChat Pay');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (5, 4, 15000.00, 'TOPUP', 'Opening balance top-up via UnionPay');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (6, 5, 85000.00, 'TOPUP', 'Platinum annual credit line');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (7, 6, 12000.00, 'TOPUP', 'Opening balance top-up via Visa');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (8, 7, 30000.00, 'TOPUP', 'Opening balance top-up via PayPal');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (9, 8, 9000.00, 'TOPUP', 'Opening balance top-up via Alipay');
MERGE INTO t_credit_history (id, merchant_id, amount, type, description) KEY (id)
    VALUES (10, 5, 1280.00, 'DEDUCT', 'Bulk coffee restock settlement');

-- Notifications
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (1, 1, 'Low Stock Alert', 'Your Organic Roast Coffee Beans stock is below 10 units.', FALSE, 'ALERT');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (2, 1, 'Order Dispatched', 'Restock order ORD-20261201-001 has been dispatched from node 8081.', FALSE, 'ORDER');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (3, 1, 'Tier Upgraded', 'Welcome to GOLD tier membership — enjoy 10% off every restock.', TRUE, 'SYSTEM');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (4, 2, 'Refund Completed', 'A refund of $380.00 has been credited to your account.', TRUE, 'CREDIT');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (5, 5, 'Monthly Statement Ready', 'Your November wholesale statement is now available.', FALSE, 'SYSTEM');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (6, 7, 'Supplier Evaluation Due', 'Please review supplier Harbour Grains Co. this quarter.', FALSE, 'ALERT');
MERGE INTO t_notification (id, user_id, title, content, is_read, type) KEY (id)
    VALUES (7, 4, 'Credit Balance Low', 'Your remaining credit is below $5,000.', FALSE, 'CREDIT');

-- Activity logs
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (1, 1, 'LOGIN', 'AUTH', 'User logged in', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (2, 1, 'ORDER_CREATE', 'PROCUREMENT', 'Created restock order for SKU-1001', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (3, 1, 'ORDER_DISPATCH', 'PROCUREMENT', 'Dispatched restock order ORD-20261201-001', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (4, 2, 'LOGIN', 'AUTH', 'User logged in', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (5, 5, 'TIER_UPGRADE', 'MEMBERSHIP', 'Upgraded to UNLIMITED PRO tier', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (6, 7, 'SUPPLIER_REVIEW', 'PROCUREMENT', 'Rated supplier Harbor Spice Traders 4.7', '127.0.0.1');
MERGE INTO t_activity_log (id, user_id, action, module, details, ip_address) KEY (id)
    VALUES (7, 100, 'CONFIG_UPDATE', 'SYSTEM', 'Updated bulk discount rate to 0.98', '10.0.0.5');
