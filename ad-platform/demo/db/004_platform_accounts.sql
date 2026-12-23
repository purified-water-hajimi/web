SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS platform_roles (
    code VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    name VARCHAR(40) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO platform_roles (code, name) VALUES
    ('ADMIN', '系统管理员'),
    ('ADVERTISER', '广告投放商'),
    ('PUBLISHER', '广告位提供者')
ON DUPLICATE KEY UPDATE code = platform_roles.code;

CREATE TABLE IF NOT EXISTS platform_members (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    member_type VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uq_member_type (id, member_type),
    CONSTRAINT ck_member_type CHECK (member_type IN ('ADVERTISER', 'PUBLISHER')),
    CONSTRAINT ck_member_enabled CHECK (enabled IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO platform_members (id, name, member_type) VALUES
    (1, '演示商家 A', 'ADVERTISER'),
    (2, '演示商家 B', 'ADVERTISER')
ON DUPLICATE KEY UPDATE id = platform_members.id;

CREATE TABLE IF NOT EXISTS platform_users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) COLLATE utf8mb4_0900_as_ci NOT NULL,
    password_hash VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    role_code VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    member_id BIGINT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uq_username (username),
    CONSTRAINT ck_username CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CONSTRAINT ck_hash CHECK (CHAR_LENGTH(TRIM(password_hash)) > 0),
    CONSTRAINT ck_user_enabled CHECK (enabled IN (0, 1)),
    CONSTRAINT ck_user_member CHECK (
        (role_code = 'ADMIN' AND member_id IS NULL) OR
        (role_code <> 'ADMIN' AND member_id IS NOT NULL)
    ),
    CONSTRAINT fk_user_role FOREIGN KEY (role_code) REFERENCES platform_roles (code),
    CONSTRAINT fk_user_member FOREIGN KEY (member_id, role_code)
        REFERENCES platform_members (id, member_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
