CREATE TABLE IF NOT EXISTS posts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author VARCHAR(48) NOT NULL,
    body VARCHAR(280) NOT NULL,
    art VARCHAR(16) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS likes (
    post_id BIGINT NOT NULL,
    visitor VARCHAR(32) NOT NULL,
    PRIMARY KEY (post_id, visitor),
    FOREIGN KEY (post_id) REFERENCES posts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS replies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    author VARCHAR(48) NOT NULL,
    body VARCHAR(160) NOT NULL,
    FOREIGN KEY (post_id) REFERENCES posts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO posts(id,author,body,art) VALUES
    (1,'阿栗的厨房','#早餐日记# 烤了一盘燕麦坚果脆，趁热撒一点海盐。明天的酸奶搭档有了！','sun'),
    (2,'球场边的小路','#下班去运动# 今天的球场被晚霞染成了橘子色。约好只打半小时，结果最后一个才走。','court'),
    (3,'林间来信','#去看海吧# 沿着海边的小路走到尽头，刚好赶上一班白色渡轮。把今天的蓝色分你一半。','bay')
ON DUPLICATE KEY UPDATE id=posts.id;
