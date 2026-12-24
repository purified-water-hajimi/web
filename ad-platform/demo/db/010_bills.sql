CREATE TABLE IF NOT EXISTS bills (
    member_id BIGINT NOT NULL,
    event_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    delivery_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    kind ENUM('view','click') NOT NULL,
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (member_id, event_id),
    UNIQUE KEY uq_charge (delivery_id, kind),
    FOREIGN KEY (member_id) REFERENCES platform_members(id),
    FOREIGN KEY (delivery_id) REFERENCES deliveries(id)
) ENGINE=InnoDB;
