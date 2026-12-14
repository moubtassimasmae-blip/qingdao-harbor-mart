-- Warehouse schema (H2 running in MySQL compatibility mode)
CREATE TABLE IF NOT EXISTS t_warehouse_product
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku_code        VARCHAR(64)  NOT NULL UNIQUE,
    product_name    VARCHAR(128) NOT NULL,
    wholesale_price DECIMAL(10, 2) NOT NULL,
    min_order_qty   INT DEFAULT 5,
    available_stock INT DEFAULT 0
);

-- Multiple Warehouses
CREATE TABLE IF NOT EXISTS t_warehouse
(
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(64) NOT NULL,
    location  VARCHAR(128),
    status    INT DEFAULT 1 -- 1: active, 0: maintenance
);

-- Stock per warehouse
CREATE TABLE IF NOT EXISTS t_stock
(
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id      BIGINT NOT NULL,
    product_id        BIGINT NOT NULL,
    quantity          INT DEFAULT 0,
    reserved_quantity INT DEFAULT 0,
    UNIQUE (warehouse_id, product_id),
    CONSTRAINT fk_stock_warehouse FOREIGN KEY (warehouse_id) REFERENCES t_warehouse (id),
    CONSTRAINT fk_stock_product   FOREIGN KEY (product_id)   REFERENCES t_warehouse_product (id)
);

-- Stock transfers between warehouses
CREATE TABLE IF NOT EXISTS t_stock_transfer
(
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    from_warehouse_id BIGINT NOT NULL,
    to_warehouse_id   BIGINT NOT NULL,
    product_id        BIGINT NOT NULL,
    quantity          INT    NOT NULL,
    status            VARCHAR(20) DEFAULT 'PENDING', -- PENDING, COMPLETED, CANCELLED
    created_at        TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transfer_from    FOREIGN KEY (from_warehouse_id) REFERENCES t_warehouse (id),
    CONSTRAINT fk_transfer_to      FOREIGN KEY (to_warehouse_id)   REFERENCES t_warehouse (id),
    CONSTRAINT fk_transfer_product FOREIGN KEY (product_id)        REFERENCES t_warehouse_product (id)
);
