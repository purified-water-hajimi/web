SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO slots (member_id, code, name)
SELECT u.member_id, 'feed-card-01', IF(u.username='news','头条下方','广场推荐')
FROM platform_users u
WHERE u.username IN ('news','feed') AND u.role_code='PUBLISHER'
  AND NOT EXISTS (
    SELECT 1 FROM slots s WHERE s.member_id=u.member_id AND s.code='feed-card-01'
  );

INSERT INTO ads (merchant_id, name, category, status, creative_url, budget_amount)
SELECT u.member_id, sample.title, sample.kind, 'APPROVED',
       CONCAT('http://127.0.0.1:8082/goods/', sample.art, '.svg'), 50.00
FROM (
    SELECT 'merchant' AS login, '日日选物 · 轻量网面跑鞋' AS title, '运动鞋' AS kind, 'run' AS art
    UNION ALL SELECT 'merchant', '日日选物 · 纯棉圆领短袖', '衣服', 'tee'
    UNION ALL SELECT 'merchant-b', '周末球场 · 七号训练球', '篮球', 'ball'
    UNION ALL SELECT 'merchant-b', '谷物早餐 · 即食燕麦', '燕麦', 'oats'
    UNION ALL SELECT 'merchant-b', '早安计划 · 燕麦试吃装', '通用', 'oats'
) sample
JOIN platform_users u ON u.username=sample.login AND u.role_code='ADVERTISER'
WHERE NOT EXISTS (
    SELECT 1 FROM ads a WHERE a.merchant_id=u.member_id AND a.name=sample.title
);

COMMIT;
