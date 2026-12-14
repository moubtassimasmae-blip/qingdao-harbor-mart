-- Merchant schema (H2 running in MySQL compatibility mode)
CREATE TABLE IF NOT EXISTS t_merchant
(
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(64)  NOT NULL UNIQUE,
    password       VARCHAR(128) NOT NULL,
    store_name     VARCHAR(128),
    tier           VARCHAR(16)  DEFAULT 'SILVER',
    credit_balance DECIMAL(10, 2) DEFAULT 0.00,
    status         INT          DEFAULT 1
);

-- Users and Roles for RBAC
CREATE TABLE IF NOT EXISTS t_user
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(64)  NOT NULL UNIQUE,
    password   VARCHAR(128) NOT NULL,
    email      VARCHAR(128),
    status     INT          DEFAULT 1,
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS t_role
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name   VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(128)
);

CREATE TABLE IF NOT EXISTS t_user_role
(
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES t_user (id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES t_role (id)
);

-- Loyalty and Credit History
CREATE TABLE IF NOT EXISTS t_loyalty_point
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    points      INT    DEFAULT 0,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_loyalty_merchant FOREIGN KEY (merchant_id) REFERENCES t_merchant (id)
);

CREATE TABLE IF NOT EXISTS t_credit_history
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT         NOT NULL,
    amount      DECIMAL(10, 2) NOT NULL,
    type        VARCHAR(16)    NOT NULL, -- TOPUP, DEDUCT, REFUND
    description VARCHAR(255),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_credit_merchant FOREIGN KEY (merchant_id) REFERENCES t_merchant (id)
);
CREATE INDEX IF NOT EXISTS idx_credit_merchant ON t_credit_history (merchant_id);

-- Notifications
CREATE TABLE IF NOT EXISTS t_notification
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    title      VARCHAR(128) NOT NULL,
    content    TEXT,
    is_read    BOOLEAN      DEFAULT FALSE,
    type       VARCHAR(32),
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES t_user (id)
);
CREATE INDEX IF NOT EXISTS idx_notification_user ON t_notification (user_id);

-- Activity Logs
CREATE TABLE IF NOT EXISTS t_activity_log
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT      NOT NULL,
    action     VARCHAR(64) NOT NULL,
    module     VARCHAR(64),
    details    TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_user FOREIGN KEY (user_id) REFERENCES t_user (id)
);
CREATE INDEX IF NOT EXISTS idx_activity_user ON t_activity_log (user_id);

-- Live payment intents opened against external providers (Alipay / WeChat / card / PayPal / UnionPay)
CREATE TABLE IF NOT EXISTS t_payment_intent
(
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    intent_no    VARCHAR(48)  NOT NULL UNIQUE,
    merchant_id  BIGINT       NOT NULL,
    provider     VARCHAR(32)  NOT NULL,
    kind         VARCHAR(16)  NOT NULL,
    amount       DECIMAL(12, 2) NOT NULL,
    currency     VARCHAR(8)   DEFAULT 'USD',
    status       VARCHAR(16)  DEFAULT 'PENDING',
    code_url     VARCHAR(1024),
    redirect_url VARCHAR(1024),
    provider_ref VARCHAR(128),
    reference    VARCHAR(128),
    message      VARCHAR(512),
    created_at   TIMESTAMP,
    updated_at   TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_payment_merchant ON t_payment_intent (merchant_id);
