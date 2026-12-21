SET NAMES utf8mb4;

INSERT INTO ads (id, merchant_id, name, status, rejection_reason)
VALUES
    (1, 1, '运动鞋广告', 'PENDING', NULL),
    (2, 1, '衣服广告', 'APPROVED', NULL),
    (3, 1, '篮球广告', 'REJECTED', '图片未显示完整商品'),
    (4, 2, '咖啡机广告', 'REJECTED', '图片不清晰')
ON DUPLICATE KEY UPDATE id = ads.id;
