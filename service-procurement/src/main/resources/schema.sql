-- Procurement schema (H2 running in MySQL compatibility mode)
CREATE TABLE IF NOT EXISTS t_restock_order
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no        VARCHAR(64)  NOT NULL UNIQUE,
    merchant_id     BIGINT       NOT NULL,
    product_id      BIGINT       NOT NULL,
    quantity        INT          NOT NULL,
    unit_price      DECIMAL(10, 2) NOT NULL,
    total_amount    DECIMAL(10, 2) NOT NULL,
    order_status    VARCHAR(20)  NOT NULL,
    warehouse_node  VARCHAR(20),
    approver_id     BIGINT,
    approval_remark VARCHAR(255),
    -- Idempotency key (header value or derived request fingerprint) guarding against
    -- duplicate orders / double deductions when a restock request is retried.
    idempotency_key VARCHAR(160),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_restock_order_idem UNIQUE (idempotency_key)
);

-- Approval history for restock requests
CREATE TABLE IF NOT EXISTS t_restock_approval_history
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id        BIGINT       NOT NULL,
    approver_id     BIGINT       NOT NULL,
    action          VARCHAR(20)  NOT NULL, -- APPROVE, REJECT
    remark          VARCHAR(255),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_approval_order FOREIGN KEY (order_id) REFERENCES t_restock_order (id)
);
CREATE INDEX IF NOT EXISTS idx_approval_order ON t_restock_approval_history (order_id);

-- Returns and Refunds
CREATE TABLE IF NOT EXISTS t_return_request
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id        BIGINT       NOT NULL,
    reason          VARCHAR(255) NOT NULL,
    status          VARCHAR(20)  DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_return_order FOREIGN KEY (order_id) REFERENCES t_restock_order (id)
);
CREATE INDEX IF NOT EXISTS idx_return_order ON t_return_request (order_id);

CREATE TABLE IF NOT EXISTS t_refund_record
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_id       BIGINT         NOT NULL,
    amount          DECIMAL(10, 2) NOT NULL,
    status          VARCHAR(20)    DEFAULT 'PENDING', -- PENDING, COMPLETED
    created_at      TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refund_return FOREIGN KEY (return_id) REFERENCES t_return_request (id)
);
CREATE INDEX IF NOT EXISTS idx_refund_return ON t_refund_record (return_id);

-- Suppliers and Evaluations
CREATE TABLE IF NOT EXISTS t_supplier
(
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(128) NOT NULL,
    contact_info VARCHAR(255),
    address      VARCHAR(255),
    category     VARCHAR(64),
    status       INT DEFAULT 1
);

CREATE TABLE IF NOT EXISTS t_supplier_evaluation
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id   BIGINT NOT NULL,
    rating        DECIMAL(3, 2),
    review        TEXT,
    evaluator_id  BIGINT,
    evaluated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_eval_supplier FOREIGN KEY (supplier_id) REFERENCES t_supplier (id)
);
CREATE INDEX IF NOT EXISTS idx_eval_supplier ON t_supplier_evaluation (supplier_id);

-- Order audit / event timeline: one row per lifecycle transition.
CREATE TABLE IF NOT EXISTS t_restock_order_event
(
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id       BIGINT       NOT NULL,
    event_type     VARCHAR(40)  NOT NULL,
    order_status   VARCHAR(20),
    warehouse_node VARCHAR(20),
    detail         VARCHAR(255),
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_event_order FOREIGN KEY (order_id) REFERENCES t_restock_order (id)
);
CREATE INDEX IF NOT EXISTS idx_event_order ON t_restock_order_event (order_id);
