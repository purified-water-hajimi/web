SET NAMES utf8mb4;
SET @ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'ads' AND column_name = 'category'
), 'SELECT 1', 'ALTER TABLE ads ADD COLUMN category VARCHAR(40) NOT NULL DEFAULT ''通用''');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
