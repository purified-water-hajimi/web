CREATE TABLE IF NOT EXISTS stories (
    id BIGINT PRIMARY KEY,
    section VARCHAR(20) NOT NULL,
    title VARCHAR(120) NOT NULL,
    intro VARCHAR(255) NOT NULL,
    body TEXT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO stories VALUES
(1,'城事','老码头的清晨，跑步的人比船先到','沿江步道新贯通的两公里，把三座旧仓库和一片芦苇滩串了起来。','早上六点，江堤边的早餐摊刚摆出第一笼包子，跑团已经折返。旧码头保留了岸边的系船柱，仓库屋檐下添了长凳和饮水点。沿蓝色路标向东，约二十分钟就能走到观鸟台。'),
(2,'文化','书店把放映机搬到了桥下','每周五傍晚，桥墩之间会升起一块白色幕布。','第一场放的是居民拍下的老街影像。镜头里的修车铺如今成了书店，老店主带着孙女坐在第一排。下周的片单将由街坊投票决定。'),
(3,'运动','社区球场试行半场轮换','晚高峰时段，每隔十五分钟就有一组新球友上场。','球场入口放了一块手写排队板，三人即可组队登记。西侧半场保留给刚学篮球的小朋友，东侧半场安排自由对抗。'),
(4,'生活','菜场二楼开了一间共享厨房','买一把青菜上楼，跟邻居学做一道家常菜。','共享厨房有六个灶台，首月开放周末午间时段。居民带来食材和各自的拿手菜谱，值班志愿者负责登记与清洁。')
ON DUPLICATE KEY UPDATE id=stories.id;
