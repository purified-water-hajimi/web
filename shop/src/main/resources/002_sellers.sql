CREATE TABLE IF NOT EXISTS sellers (
    login VARCHAR(40) PRIMARY KEY,
    pass_hash VARCHAR(255) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO sellers(login) VALUES ('seller') ON DUPLICATE KEY UPDATE login=sellers.login;

SET @ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='products' AND column_name='owner'
), 'SELECT 1', 'ALTER TABLE products MODIFY id BIGINT NOT NULL AUTO_INCREMENT,
    ADD owner VARCHAR(40) NOT NULL DEFAULT ''seller'',
    ADD listed BOOLEAN NOT NULL DEFAULT TRUE,
    ADD FOREIGN KEY (owner) REFERENCES sellers(login)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
