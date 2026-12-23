CREATE TABLE IF NOT EXISTS interests (
    visitor VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    category VARCHAR(40) NOT NULL,
    CONSTRAINT ck_visitor CHECK (CHAR_LENGTH(TRIM(visitor)) > 0),
    CONSTRAINT ck_category CHECK (CHAR_LENGTH(TRIM(category)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
