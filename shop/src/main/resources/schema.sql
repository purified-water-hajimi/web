CREATE TABLE IF NOT EXISTS products (
    id BIGINT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    category VARCHAR(40) NOT NULL,
    price DECIMAL(10,2) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO products (id,name,category,price) VALUES
    (1,'轻量网面跑鞋','运动鞋',269),
    (2,'纯棉圆领短袖','衣服',89),
    (3,'室内外训练篮球','篮球',139),
    (4,'原味即食燕麦','燕麦',29)
ON DUPLICATE KEY UPDATE id=products.id;
