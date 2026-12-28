CREATE TABLE IF NOT EXISTS ad_sources (
    merchant_id BIGINT NOT NULL,
    request_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    product_id BIGINT NOT NULL CHECK (product_id > 0),
    ad_id BIGINT UNIQUE,
    PRIMARY KEY (merchant_id, request_id),
    FOREIGN KEY (merchant_id) REFERENCES platform_members(id),
    FOREIGN KEY (ad_id) REFERENCES ads(id)
) ENGINE=InnoDB;
