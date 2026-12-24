CREATE TABLE IF NOT EXISTS view_events (
    member_id BIGINT NOT NULL,
    event_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    visitor VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    product_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    viewed_at BIGINT NOT NULL,
    PRIMARY KEY (member_id, event_id),
    FOREIGN KEY (member_id) REFERENCES platform_members(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS interest_clock (
    visitor VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    latest BIGINT NOT NULL
) ENGINE=InnoDB;
