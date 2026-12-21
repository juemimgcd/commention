-- Only for a fresh lab database after 01-seed.sql.
CREATE TABLE IF NOT EXISTS tb_seckill_activity_init (
    voucher_id BIGINT UNSIGNED NOT NULL,
    initial_stock INT NOT NULL,
    begin_second BIGINT NOT NULL,
    end_second BIGINT NOT NULL,
    state VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    next_attempt_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (voucher_id),
    KEY idx_state_due (state, next_attempt_at, voucher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE tb_voucher_order
    ADD UNIQUE KEY uk_user_voucher (user_id, voucher_id);

CREATE TABLE IF NOT EXISTS tb_seckill_order_decision (
    order_id BIGINT NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    voucher_id BIGINT UNSIGNED NOT NULL,
    outcome VARCHAR(32) NOT NULL,
    existing_order_id BIGINT NULL,
    redis_archived_at DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
