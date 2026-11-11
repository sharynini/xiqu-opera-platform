-- =============================================================
-- 戏曲文化交流平台 · 数据库初始化脚本（幂等，可重复执行）
-- 适用：MySQL 8.0+
-- 执行：mysql -u root -p < xiqu.sql
--
-- 说明：
--   1. 建库与建表均使用 IF NOT EXISTS，重复执行不会报错也不会丢数据；
--   2. 索引内联写在建表语句中；已有旧库缺失的索引由下方存储过程补齐；
--   3. 演示数据仅在对应表为空时插入，不会产生重复数据；
--   4. 管理员账号不内置，注册后手动执行：
--        UPDATE user SET role = 'admin' WHERE username = '你的管理员账号';
-- =============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 建库（不再使用 DROP DATABASE，避免误删生产数据）
CREATE DATABASE IF NOT EXISTS xiqu_db
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE xiqu_db;

-- =============================================================
-- 一、表结构
-- =============================================================

-- 用户表
CREATE TABLE IF NOT EXISTS user (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(255) NOT NULL,
  email VARCHAR(100) NOT NULL,
  phone VARCHAR(20) DEFAULT NULL,
  nickname VARCHAR(50) DEFAULT NULL,
  -- 头像存 Base64 或 URL，需大字段（旧库由下方存储过程升级为 MEDIUMTEXT）
  avatar MEDIUMTEXT DEFAULT NULL,
  bio TEXT,
  role VARCHAR(20) DEFAULT 'user',
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户兴趣表
CREATE TABLE IF NOT EXISTS user_interest (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  interest VARCHAR(50) NOT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 剧目表
CREATE TABLE IF NOT EXISTS opera (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  image_url VARCHAR(500) DEFAULT NULL,
  era VARCHAR(50) DEFAULT NULL,
  author VARCHAR(100) DEFAULT NULL,
  synopsis TEXT,
  classic_lines TEXT,
  main_characters TEXT,
  duration INT DEFAULT NULL,
  -- 资料来源说明
  source VARCHAR(500) DEFAULT NULL,
  -- 点赞总数（由 user_like 表联动维护）
  like_count INT DEFAULT 0,
  status TINYINT DEFAULT 1,
  view_count INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_opera_category (category),
  KEY idx_opera_view_count (view_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI 推荐反馈表
CREATE TABLE IF NOT EXISTS recommend_feedback (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  opera_id BIGINT DEFAULT NULL,
  feedback_type VARCHAR(20) NOT NULL,
  ai_response TEXT,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_id (user_id),
  KEY idx_opera_id (opera_id),
  KEY idx_feedback_user_type (user_id, feedback_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 社区帖子表
CREATE TABLE IF NOT EXISTS post (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  category VARCHAR(50) DEFAULT NULL,
  view_count INT DEFAULT 0,
  like_count INT DEFAULT 0,
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_id (user_id),
  KEY idx_post_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 帖子评论表
CREATE TABLE IF NOT EXISTS comment (
  id BIGINT NOT NULL AUTO_INCREMENT,
  post_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  content TEXT NOT NULL,
  parent_id BIGINT DEFAULT NULL,
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_post_id (post_id),
  KEY idx_user_id (user_id),
  KEY idx_comment_post_status (post_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 通用点赞表（剧目/帖子/经典台词共用）
-- target_type: opera-剧目 post-帖子 line-经典台词
-- extra_id: 台词点赞时记录台词序号，其余为 0
-- 唯一键保证同一用户对同一目标只能点赞一次
CREATE TABLE IF NOT EXISTS user_like (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  target_type VARCHAR(20) NOT NULL,
  target_id BIGINT NOT NULL,
  extra_id INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_like (user_id, target_type, target_id, extra_id),
  KEY idx_like_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户剧目收藏表
CREATE TABLE IF NOT EXISTS user_favorite (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  opera_id BIGINT NOT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_opera (user_id, opera_id),
  KEY idx_opera_id (opera_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI 问答统计表
CREATE TABLE IF NOT EXISTS ai_chat_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ai_chat_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 管理后台操作审计日志
CREATE TABLE IF NOT EXISTS admin_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  admin_id BIGINT DEFAULT NULL,
  admin_name VARCHAR(50) DEFAULT NULL,
  method VARCHAR(10) DEFAULT NULL,
  path VARCHAR(255) DEFAULT NULL,
  duration BIGINT DEFAULT NULL,
  success TINYINT DEFAULT 1,
  error_message VARCHAR(500) DEFAULT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_admin_created (admin_id, created_at),
  KEY idx_audit_path (path)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =============================================================
-- 二、补索引（仅对"已存在的旧表"生效）
-- CREATE TABLE IF NOT EXISTS 对已存在的表是空操作，
-- 因此旧库需要这段存储过程把缺失的索引补上。
-- =============================================================

DROP PROCEDURE IF EXISTS add_index_if_not_exists;
DELIMITER $$
CREATE PROCEDURE add_index_if_not_exists(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_columns VARCHAR(255)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND index_name = p_index
    ) THEN
        SET @ddl = CONCAT('CREATE INDEX ', p_index, ' ON ', p_table, ' (', p_columns, ')');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_index_if_not_exists('opera', 'idx_opera_category', 'category');
CALL add_index_if_not_exists('opera', 'idx_opera_view_count', 'view_count');
CALL add_index_if_not_exists('post', 'idx_post_status_created', 'status, created_at');
CALL add_index_if_not_exists('comment', 'idx_comment_post_status', 'post_id, status');
CALL add_index_if_not_exists('recommend_feedback', 'idx_feedback_user_type', 'user_id, feedback_type');
CALL add_index_if_not_exists('ai_chat_log', 'idx_ai_chat_log_created', 'created_at');

DROP PROCEDURE IF EXISTS add_index_if_not_exists;

-- =============================================================
-- 二点五、补列（仅对"已存在的旧表"生效）
-- 旧库缺少的列在这里补齐；user.avatar 升级为 MEDIUMTEXT 以支持 Base64 头像。
-- =============================================================

DROP PROCEDURE IF EXISTS upgrade_old_tables;
DELIMITER $$
CREATE PROCEDURE upgrade_old_tables()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'opera' AND column_name = 'like_count'
    ) THEN
        ALTER TABLE opera ADD COLUMN like_count INT DEFAULT 0 AFTER duration;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'opera' AND column_name = 'source'
    ) THEN
        ALTER TABLE opera ADD COLUMN source VARCHAR(500) DEFAULT NULL COMMENT '资料来源说明' AFTER duration;
    END IF;

    -- 视频功能已下线：删除旧库中遗留的视频字段
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'opera' AND column_name = 'bvid'
    ) THEN
        ALTER TABLE opera DROP COLUMN bvid;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'opera' AND column_name = 'video_url'
    ) THEN
        ALTER TABLE opera DROP COLUMN video_url;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'user'
          AND column_name = 'avatar' AND data_type = 'varchar'
    ) THEN
        ALTER TABLE user MODIFY avatar MEDIUMTEXT DEFAULT NULL;
    END IF;
END$$
DELIMITER ;

CALL upgrade_old_tables();
DROP PROCEDURE IF EXISTS upgrade_old_tables;

-- =============================================================
-- 三、演示数据（仅在表为空时插入，重复执行不会产生重复数据）
-- =============================================================

DROP PROCEDURE IF EXISTS seed_demo_data;
DELIMITER $$
CREATE PROCEDURE seed_demo_data()
BEGIN
    -- 剧目
    IF (SELECT COUNT(*) FROM opera) = 0 THEN
        INSERT INTO opera (name, category, era, author, synopsis, classic_lines, main_characters, image_url, view_count, duration, status) VALUES
        ('霸王别姬', '京剧', '民国', '齐如山', '楚汉相争，西楚霸王项羽被汉军围困于垓下。夜闻四面楚歌，项羽知大势已去，与虞姬帐中对饮诀别。虞姬为不拖累霸王突围，拔剑自刎。此剧以「别」字贯穿，展现英雄末路与忠贞爱情，是京剧旦角与老生对戏的经典之作。', '力拔山兮气盖世，时不利兮骓不逝。\n骓不逝兮可奈何，虞兮虞兮奈若何！', '项羽：西楚霸王，武艺高强；虞姬：项羽爱妃，忠贞不渝', NULL, 1560, 120, 1),
        ('贵妃醉酒', '京剧', '唐代', '梅兰芳', '唐明皇与杨贵妃约定在百花亭宴饮，明皇却转去梅妃处。杨贵妃独自在百花亭设宴，由期待到失望，由微醺到醉态，以优美身段与水袖展现贵妃的孤寂与傲骨。梅兰芳先生将此剧打磨为梅派代表剧目。', '海岛冰轮初转腾，见玉兔又早东升。\n那冰轮离海岛，乾坤分外明，皓月当空。', '杨玉环：唐明皇贵妃，雍容华贵', NULL, 890, 90, 1),
        ('牡丹亭', '昆曲', '明代', '汤显祖', '南安太守之女杜丽娘在春日游园时，于梦中与书生柳梦梅相遇相恋。醒后相思成疾，临终留下自画像。三年后柳梦梅拾得画像，杜丽娘还魂复生，二人冲破礼教束缚，终成眷属。', '情不知所起，一往而深，生者可以死，死可以生。\n不到园林，怎知春色如许。', '杜丽娘：太守之女；柳梦梅：书生', NULL, 2340, 180, 1),
        ('长生殿', '昆曲', '清代', '洪昇', '唐明皇与杨贵妃在长生殿七夕盟誓，安史之乱爆发，贵妃在马嵬坡被赐死。明皇日夜思念，最终在月宫与贵妃重逢。以「长恨」为主题，展现帝王爱情的悲剧与永恒。', '愿此生终老温柔，白云不羡仙乡。\n七月七日长生殿，夜半无人私语时。', '李隆基：唐明皇；杨玉环：贵妃', NULL, 1120, 150, 1),
        ('桃花扇', '昆曲', '清代', '孔尚任', '明末才子侯方域与名妓李香君相爱，以血染桃花扇为定情之物。后南明灭亡，李香君出家，侯方域削发为僧。以一把桃花扇串联爱情与家国兴亡。', '溅血点作桃花扇，比着枝头分外鲜。\n眼见他起朱楼，眼见他宴宾客，眼见他楼塌了。', '侯方域：才子；李香君：名妓，气节高尚', NULL, 780, 160, 1),
        ('红楼梦', '越剧', '清代', '曹雪芹', '根据古典名著《红楼梦》改编，以贾宝玉、林黛玉、薛宝钗的爱情婚姻为主线，展现贾府由盛转衰的全过程。越剧版以细腻婉转的唱腔，突出「木石前盟」与「金玉良缘」的冲突。', '天上掉下个林妹妹，似一朵轻云刚出岫。\n一个是阆苑仙葩，一个是美玉无瑕。', '贾宝玉：荣国府公子；林黛玉：寄居贾府的表妹', NULL, 2100, 180, 1),
        ('梁山伯与祝英台', '越剧', '东晋', '袁雪芬', '祝英台女扮男装赴杭求学，与同窗梁山伯三载情深。英台被迫嫁人，山伯抑郁而终，英台出嫁日投坟化蝶，与山伯双双飞舞。被誉为「东方的罗密欧与朱丽叶」。', '三载同窗情似海，山伯难舍祝英台。\n彩虹万里百花开，花间蝴蝶成双对，千年万代不分开。', '梁山伯：书生；祝英台：女扮男装求学', NULL, 2980, 150, 1),
        ('西厢记', '越剧', '元代', '王实甫', '书生张君瑞与相国千金崔莺莺一见钟情，在侍女红娘的帮助下，以「拷红」等经典情节冲破封建礼教束缚，终成眷属。', '愿天下有情的都成了眷属。\n碧云天，黄花地，西风紧，北雁南飞。', '张君瑞：书生；崔莺莺：相国千金；红娘：侍女', NULL, 1670, 140, 1),
        ('女驸马', '黄梅戏', '明代', '陆洪非', '才女冯素珍女扮男装进京赶考，中状元后被招为驸马。洞房之夜向公主坦白身份，公主感其才德，奏请皇上赦免其夫，三人团圆。', '为救李郎离家园，谁料皇榜中状元。\n中状元着红袍，帽插宫花好哇好新鲜。', '冯素珍：女驸马；公主：皇家公主', NULL, 1450, 110, 1),
        ('天仙配', '黄梅戏', '东晋', '严凤英', '玉帝之女七仙女厌倦天庭束缚，下凡与卖身葬父的孝子董永相遇，以「你耕田来我织布」结为夫妻。后被玉帝强行召回，留下千古绝唱。', '树上的鸟儿成双对，绿水青山带笑颜。\n你耕田来我织布，我挑水来你浇园。', '七仙女：七姐；董永：孝子', NULL, 2010, 100, 1),
        ('花木兰', '豫剧', '南北朝', '常香玉', '北朝时期，花木兰见父亲年迈仍被征召入伍，毅然女扮男装替父从军。征战十二载，屡立战功，封将军后辞官不受，归家恢复女儿身。', '刘大哥讲话理太偏，谁说女子享清闲。\n男子打仗到边关，女子纺织在家园。', '花木兰：女中豪杰，替父从军', NULL, 1890, 130, 1),
        ('穆桂英挂帅', '豫剧', '宋代', '常香玉', '佘太君百岁庆寿，忽闻西夏来犯。五十三岁的穆桂英本已退隐，见国家危难，毅然挂帅出征，大破天门阵。', '我不挂帅谁挂帅，我不领兵谁领兵。\n辕门外三声炮如同雷震，天波府里走出来我保国臣。', '穆桂英：杨家将女将，53岁挂帅', NULL, 1340, 140, 1),
        ('白蛇传', '川剧', '宋代', '民间传说', '白蛇化身白素贞与许仙在断桥相遇相恋，结为夫妻。法海和尚从中作梗，白素贞水漫金山寺救夫，最终被镇于雷峰塔下。', '千年等一回，我无悔。\n西湖美景三月天，春雨如酒柳如烟。', '白素贞：白蛇；许仙：书生；法海：和尚', NULL, 2560, 150, 1),
        ('彩楼记', '川剧', '元代', '民间传说', '吕蒙正落魄时与刘翠屏在彩楼招亲结缘，刘翠屏不离不弃。后吕蒙正中状元，不忘糟糠之妻，二人团圆。', '贫贱之交不可忘，糟糠之妻不下堂。\n彩楼高挂招贤榜，绣球抛落穷书生。', '吕蒙正：书生；刘翠屏：小姐', NULL, 670, 120, 1),
        ('打金枝', '晋剧', '唐代', '民间传说', '唐代宗之女升平公主与驸马郭暧因家事争吵，郭暧打了公主。代宗明事理不予责罚，以「不痴不聋，不做家翁」化解矛盾。', '不痴不聋，不做家翁。\n金枝玉叶本尊贵，驸马也要讲情理。', '郭暧：驸马；升平公主：公主', NULL, 890, 100, 1),
        ('四郎探母', '京剧', '宋代', '杨氏家族故事', '杨家将杨四郎被辽国俘虏，改名木易，与铁镜公主成婚。十五年后得知母亲佘太君出征，杨四郎冒死探母，与佘太君重逢。', '一见娇儿泪满腮，点点珠泪洒下来。\n儿想娘来娘想儿，母子相逢在阵前。', '杨四郎：杨家将；铁镜公主：辽国公主', NULL, 1230, 130, 1),
        ('空城计', '京剧', '三国', '罗贯中', '诸葛亮在西城无兵守城，大开城门，在城楼抚琴。司马懿疑有埋伏而退兵。以智谋化解危机，是京剧老生经典唱段。', '我正在城楼观山景，耳听得城外乱纷纷。\n旌旗招展空翻影，却原来是司马发来的兵。', '诸葛亮：蜀汉丞相；司马懿：魏国大都督', NULL, 1780, 80, 1),
        ('三岔口', '京剧', '宋代', '民间故事', '任堂惠与刘利华在黑暗的三岔口客栈中因误会而武斗，展现京剧短打武戏的精湛技艺，是武生经典剧目。', '（以武打动作为主，展现短打技艺）', '任堂惠：侠客；刘利华：店主', NULL, 980, 60, 1),
        ('七品芝麻官', '豫剧', '明代', '地方戏', '七品知县唐成不畏权贵，巧断冤案，为民做主。以「当官不为民做主，不如回家卖红薯」展现清官风骨。', '当官不为民做主，不如回家卖红薯。\n七品芝麻官，也要为百姓伸冤。', '唐成：七品知县', NULL, 760, 110, 1),
        ('智取威虎山', '京剧', '现代', '曲波', '解放战争时期，侦察英雄杨子荣深入威虎山匪巢，以机智勇敢智取匪首座山雕，展现革命英雄主义精神。', '今日痛饮庆功酒，壮志未酬誓不休。\n来日方长显身手，甘洒热血写春秋。', '杨子荣：侦察英雄；座山雕：匪首', NULL, 1450, 150, 1);
    END IF;

    -- 演示用户（戏迷雅韵密码：12345678a；admin 密码：Admin12345，均符合安全策略）
    IF (SELECT COUNT(*) FROM user) = 0 THEN
        INSERT INTO user (username, password, email, nickname, status, role) VALUES
        ('戏迷雅韵', '$2a$10$Vz2sX5/CzIUzLZRzCxCLiexPv/ThPvSAIUfmk26RXj1dcavi5VZ1G', 'demo@xiqu.com', '戏迷雅韵', 1, 'user'),
        ('admin', '$2a$10$8LGPidjv7IXqyeWHbsl6P.yY/AjLRFy7mhwh0yb4/NPH14aY0C8h6', 'admin@xiqu.com', '平台管理员', 1, 'admin');
    END IF;

    -- 社区帖子
    IF (SELECT COUNT(*) FROM post) = 0 THEN
        INSERT INTO post (user_id, title, content, category, view_count, like_count, status, created_at) VALUES
        (1, '京剧《贵妃醉酒》舞台赏析', '梅兰芳先生的《贵妃醉酒》将旦角的身段与唱腔融为一体。百花亭中，杨玉环举杯独饮，醉态婀娜，水袖翻飞间尽显盛唐风华。「海岛冰轮初转腾」一句，把贵妃的孤寂与傲骨唱得入木三分。', '戏曲评论', 286, 42, 1, NOW() - INTERVAL 1 DAY),
        (1, '昆曲《牡丹亭》水磨腔韵味', '昆曲被誉为「百戏之祖」，《牡丹亭》更是经典中的经典。杜丽娘「游园惊梦」一折，水磨腔婉转细腻，似行云流水。汤显祖笔下「情不知所起，一往而深」，在昆曲的唱念做打中得到了最完美的诠释。', '戏曲评论', 412, 58, 1, NOW() - INTERVAL 2 DAY),
        (1, '黄梅戏《天仙配》经典唱段分享', '「树上的鸟儿成双对，绿水青山带笑颜」——这句唱词陪伴了几代人的成长。董永与七仙女的故事，用黄梅戏清新质朴的唱腔娓娓道来，既有民间生活的烟火气，又饱含对美好爱情的向往。', '剧目推荐', 356, 35, 1, NOW() - INTERVAL 3 DAY),
        (1, '豫剧《花木兰》行当与武戏观赏', '豫剧《花木兰》中「刘大哥讲话理太偏」一段脍炙人口。花木兰女扮男装、代父从军，唱念做打兼具。豫剧唱腔高亢激昂，武戏干净利落，充分展现了中原戏曲的豪迈气概与巾帼风采。', '学习交流', 198, 28, 1, NOW() - INTERVAL 4 DAY),
        (1, '初学戏曲：认识生旦净丑四大行当', '戏曲行当分为生、旦、净、丑。生行多为男性角色，旦行扮演女性，净行脸谱鲜明、性格豪放，丑行诙谐幽默。入门时不妨从《贵妃醉酒》《三岔口》等经典折子戏开始，逐步感受各剧种的独特魅力。', '学习交流', 523, 67, 1, NOW() - INTERVAL 5 DAY);
    END IF;

    -- 帖子评论
    IF (SELECT COUNT(*) FROM comment) = 0 THEN
        INSERT INTO comment (post_id, user_id, content, status, created_at) VALUES
        (1, 1, '水袖功真是京剧旦角的精髓，贵妃醉酒里的卧鱼身段也极难练。', 1, NOW() - INTERVAL 12 HOUR),
        (1, 1, '建议配合梅兰芳先生的演出录像一起看，更能体会身段之美。', 1, NOW() - INTERVAL 8 HOUR),
        (2, 1, '牡丹亭的曲牌结构非常讲究，游园和惊梦两段对比尤为动人。', 1, NOW() - INTERVAL 20 HOUR);
    END IF;
END$$
DELIMITER ;

CALL seed_demo_data();
DROP PROCEDURE IF EXISTS seed_demo_data;

-- =============================================================
-- 四、剧目剧情介绍（幂等，按剧名覆盖为完整分段介绍，段落以换行分隔）
-- =============================================================

UPDATE opera SET synopsis = '秦朝末年，楚汉相争。西楚霸王项羽勇冠三军，却刚愎自用。汉王刘邦拜韩信为大将，定下十面埋伏之计，又派李左车假意投降楚营，用花言巧语诱项羽出兵。虞姬和老将们一再劝阻，项羽不听，率大军追到九里山，果然落入重围，苦战之后只得退守垓下。
汉军层层围困，楚军粮尽援绝。深夜项羽回到帐中，虞姬强作欢颜，为他斟酒解忧。忽然四面传来楚地歌声，原来张良命汉军齐唱楚歌，楚兵思乡心切，纷纷逃散。项羽大惊，以为楚地已尽归汉王，对酒悲歌「力拔山兮气盖世，时不利兮骓不逝」，帐外的乌骓马也嘶鸣不止。
为宽慰霸王，虞姬唱起「劝君王饮酒听虞歌，解君忧闷舞婆娑」，手持双剑起舞，剑光翻飞，悲意却愈加浓重。舞罢，汉军即将攻营，虞姬不愿拖累项羽突围，向他讨剑，趁他不备拔剑自刎。项羽抚尸痛哭，率残部杀出重围，最终在乌江边自刎而死。
本剧由梅兰芳与杨小楼于1922年首演，是梅派代表作。其中「舞剑」一场把剑术和舞蹈融为一体，是京剧旦角表演的经典段落。' WHERE name = '霸王别姬';
UPDATE opera SET synopsis = '唐玄宗天宝年间，杨玉环深受唐明皇宠爱，被封为贵妃。明皇与贵妃约好，次日同到百花亭赏花饮宴。第二天贵妃精心梳妆，在高力士、裴力士两位太监和宫女们的簇拥下前往百花亭。一路上她观赏玉石桥下鸳鸯戏水、金鱼浮游，又见大雁南飞，心情格外明媚，唱出「海岛冰轮初转腾，见玉兔，玉兔又早东升」。
百花亭中酒宴已经备好，却迟迟不见明皇驾到。忽然有人来报，圣驾已转往西宫梅妃那里去了。贵妃又惊又怨，强压下心头的醋意与失落，命宫人摆宴，独自饮酒。起初她还端庄矜持，以袖遮杯而饮；接着高、裴二人轮番敬酒，她一杯接一杯，渐渐有了醉意。
酒入愁肠，醉态越来越浓。她三次「卧鱼」，俯身嗅花；又衔杯下腰，步履踉跄；时而娇嗔着戏弄两位力士，时而对花自怜，借着醉意宣泄被冷落的孤寂与不甘。夜深了，明皇始终没有来，贵妃满怀幽怨，怅然回宫。
此剧经梅兰芳先生精心改编，删去了旧本中格调不高的表演，着重刻画贵妃内心由期盼到失望、由压抑到放纵的情感变化。「卧鱼」「衔杯」等身段，成为梅派艺术的标志。' WHERE name = '贵妃醉酒';
UPDATE opera SET synopsis = '南宋时，南安太守杜宝有个独生女儿杜丽娘，年方十六，自幼被管教得十分严格。塾师陈最良给她讲《诗经·关雎》，反倒触动了她的少女情怀。丫鬟春香偷偷领她去游从未踏足的后花园，满园春色让她感叹「原来姹紫嫣红开遍，似这般都付与断井颓垣」。
游园回来，丽娘倦极入梦，梦见在牡丹亭畔遇到一位手持柳枝的书生柳梦梅，二人一见倾心，在花神护佑下幽会。醒来后，丽娘再到花园寻梦，却只见落红满地。从此她相思成疾，日渐憔悴，临终前对镜描下自画像并题上诗句，嘱咐家人把她葬在园中梅树下。不久杜宝升官离任，在旧园建起梅花庵供奉女儿。
丽娘魂归地府，判官查明她是因情而死、阳寿未尽，便放她的魂魄去寻找梦中人。三年后，岭南书生柳梦梅赴临安应试，途中染病，借住在梅花庵，在太湖石下拾到丽娘的画像，日夜对画呼唤。丽娘的魂魄被这份深情打动，夜夜与他相会，并把实情相告。柳梦梅开棺，丽娘起死回生，二人结为夫妻。
柳梦梅应试之后，赶去淮扬拜见岳父。杜宝却认定女儿早已死去，斥他是盗墓贼，严刑拷打。危急时传来柳梦梅高中状元的喜讯，杜宝仍不肯相认。最后官司打到金殿，皇帝明断，杜家父女相认，有情人终成眷属。全剧以「情不知所起，一往而深」为核心，歌颂了冲破礼教束缚的至情。' WHERE name = '牡丹亭';
UPDATE opera SET synopsis = '唐玄宗李隆基册封杨玉环为贵妃，以金钗、钿盒作为定情信物。贵妃能歌善舞，制成《霓裳羽衣曲》，独得专宠，杨氏一门随之显贵，堂兄杨国忠位极人臣。玄宗为博贵妃一笑，命人从岭南快马进贡鲜荔枝，沿途踏坏庄稼、累死驿马。贵妃也曾因玄宗私下召见梅妃而争风吃醋，被遣出宫，后来剪下一缕青丝托人献上，二人才重归于好。
七月七日夜，两人在长生殿对着牛郎织女双星盟誓：「在天愿作比翼鸟，在地愿为连理枝」，生生世世永为夫妻。就在玄宗沉溺歌舞之时，安禄山在范阳起兵，「渔阳鼙鼓动地来」，叛军直逼长安，玄宗只得带着贵妃仓皇西逃入蜀。
行至马嵬坡，护驾的六军哗变，杀了杨国忠之后仍按兵不动，要求处死贵妃。玄宗无力保全，贵妃为保君王，自请赐死，在佛堂前的梨树下自缢。此后玄宗在入蜀栈道上听见风雨中的铃声，悲不自胜；回到长安后，又命人用香木雕成贵妃像，对像痛哭。
贵妃的魂魄悔过前非，真情感动了土地神和织女，得以重归仙籍。玄宗派道士杨通幽上天入地四处寻访，终于在月宫找到了她。中秋之夜，玄宗登上月宫与贵妃重逢，从此永为天上夫妻。全剧以李杨爱情为主线，也寄托了作者对国家兴亡的深沉感慨。' WHERE name = '长生殿';
UPDATE opera SET synopsis = '明朝末年，复社名士侯方域客居南京，经友人杨龙友引荐，结识了秦淮名妓李香君，两人一见钟情，侯方域以一柄题诗宫扇作为定情之物。被复社文人唾弃的阉党余孽阮大铖想借机拉拢侯方域，暗中托杨龙友出钱置办妆奁。香君得知真相后，当即脱下钗环衣裙，严词「却奁」，侯方域也因此和阮大铖结下了仇。
不久，阮大铖诬陷侯方域勾结左良玉，侯方域被迫离开南京，投奔史可法。崇祯皇帝自缢后，马士英、阮大铖在南京拥立福王，建立南明弘光朝廷，把持朝政，排斥异己。马士英强逼香君嫁给漕抚田仰做妾，香君誓死不从，以头撞地，鲜血溅上了定情诗扇。杨龙友把扇上的血迹点染成一枝桃花，这就是「桃花扇」的由来。
香君托苏昆生把桃花扇带给侯方域，自己却被强征入宫学戏。在马、阮举办的宴会上，她借唱曲痛骂奸臣误国，险些丧命。侯方域回到南京寻访香君，反被阮大铖抓进了监狱。
清军南下，史可法在扬州殉国，弘光政权土崩瓦解。侯方域出狱后流落到栖霞山，与同样在此避难的香君在白云庵意外重逢。两人正互诉衷肠，张道士厉声喝道：「国在哪里，家在哪里，君在哪里，父在哪里，偏是这点花月情根，割他不断么？」一语惊醒二人，侯、李撕碎桃花扇，各自出家修道。全剧「借离合之情，写兴亡之感」，是古典戏曲中的历史剧杰作。' WHERE name = '桃花扇';
UPDATE opera SET synopsis = '林黛玉幼年丧母，离开苏州投奔外祖母贾母，来到荣国府。她与表兄贾宝玉初次见面，便觉得似曾相识。宝玉厌恶读书做官，唯独与同样多愁善感、不慕名利的黛玉心意相通。两人在大观园中偷偷共读《西厢记》，情愫暗生。
暮春时节，黛玉见落花满地，想到自己寄人篱下、孤苦无依，便荷锄收葬花瓣，悲吟「侬今葬花人笑痴，他年葬侬知是谁」，宝玉在一旁听了失声痛哭。后来宝玉被父亲贾政痛打，黛玉前去探望，哭肿了双眼；宝玉托晴雯给她送去两方旧帕，黛玉在帕上题诗，两人的心事尽在不言之中。
宝黛情深，贾母、王夫人却嫌黛玉体弱多病、性情孤高，看中了端庄稳重、家世显赫的薛宝钗。王熙凤于是献上「调包计」：对宝玉谎称要娶黛玉，实际让宝钗盖上红盖头拜堂。黛玉从傻大姐口中得知真相，如遭雷击，病势急转直下，在潇湘馆中焚稿断痴情，就在宝玉成亲的鼓乐声中含恨离世。
洞房里，宝玉掀开盖头，发现新娘竟是宝钗，急着寻找黛玉，才知道她已经去世。宝玉赶到潇湘馆哭灵，「金玉良缘」的骗局让他心灰意冷，最终离家出走，斩断尘缘。越剧《红楼梦》由徐进编剧，徐玉兰、王文娟主演，「黛玉葬花」「宝玉哭灵」等唱段传唱至今。' WHERE name = '红楼梦';
UPDATE opera SET synopsis = '东晋时，上虞祝家庄祝员外的女儿祝英台聪慧好学，一心想出门求学。她女扮男装，说服父母，带着丫鬟银心前往杭州读书。途中在草桥亭遇到会稽书生梁山伯，两人志趣相投，撮土为香，结拜为兄弟。
在杭州书院同窗三年，英台对忠厚诚恳的山伯渐生情意，山伯却始终没有察觉她是女子。后来英台接到家书被催回家，临行前山伯「十八相送」。一路上英台借鸳鸯、白鹅、观音堂等景物屡屡暗示，山伯始终不解其意。英台只好假托家中有个与自己相貌一样的「九妹」，愿为他做媒，约他早日到祝家提亲，又托师母把真情转告山伯。
山伯得知真相，欣喜若狂，赶往祝家，不料祝员外早已把英台许配给太守之子马文才。楼台相会，两人悲喜交集，山伯得知婚约已定，肝肠寸断，回家后一病不起，含恨而终，临终嘱咐家人把他葬在英台出嫁必经的路旁。
英台被逼出嫁，花轿经过山伯坟前时，她执意下轿祭拜。霎时间风雨大作、电闪雷鸣，坟墓轰然裂开，英台纵身跃入，坟又重新合拢。雨过天晴，一对彩蝶从坟中飞出，在花丛间翩翩起舞。「化蝶」的结局寄托了人们对自由爱情的向往，梁祝也被称为「东方的罗密欧与朱丽叶」。' WHERE name = '梁山伯与祝英台';
UPDATE opera SET synopsis = '唐朝贞元年间，已故崔相国的夫人携女儿崔莺莺和丫鬟红娘护送灵柩回乡，因道路受阻，暂住在河中府普救寺的西厢。书生张珙（张生）赴京赶考路过此地，游寺时偶遇莺莺，惊为天人，便借住寺中。夜里他隔墙吟诗，莺莺也和诗相应。
叛将孙飞虎听说莺莺貌美，率五千兵马围住普救寺，扬言要抢她做压寨夫人。危急之中，老夫人当众许诺：谁能退兵，就把莺莺嫁给谁。张生挺身而出，写信请好友白马将军杜确发兵解围。可贼兵一退，老夫人就以莺莺早已许配侄儿郑恒为由悔婚，只让两人以兄妹相称。
张生相思成疾，红娘同情二人，在中间穿针引线，传递书信，又安排张生月下抚琴传情。莺莺碍于礼教，时而回诗相约，时而当面变卦，几经波折，终于在红娘帮助下夜赴西厢与张生相会。老夫人察觉后拷问红娘，红娘据理力争，反指老夫人言而无信。老夫人无奈应允婚事，却要求张生必须进京考取功名才能成亲。
长亭送别，莺莺依依不舍，「碧云天，黄花地，西风紧，北雁南飞」，道尽离愁。张生进京一举高中状元。郑恒趁机造谣说张生已经另娶，企图骗婚，谎言被揭穿后羞愧自尽，张生与莺莺终成眷属。全剧发出了「愿普天下有情的都成了眷属」的心声。' WHERE name = '西厢记';
UPDATE opera SET synopsis = '明代湖北襄阳，冯素珍自幼与书生李兆廷订有婚约。后来李家家道中落，冯素珍的继母嫌贫爱富，逼她退婚。李兆廷到冯府探望，反被继母诬为盗贼，送官下狱。素珍得知后心急如焚，决意设法营救。
素珍在丫鬟帮助下逃出家门，女扮男装，冒用兄长冯益民的名字进京赶考，竟一举高中状元，唱出脍炙人口的「为救李郎离家园，谁料皇榜中状元」。皇帝见新科状元才貌出众，当即招为驸马。素珍有口难辩，只得硬着头皮应下。
洞房花烛夜，素珍左右为难，先借故拖延，与公主斗智周旋，最后只得跪地坦白身份和救夫的原委。公主起初又惊又怒，要禀告父皇治她欺君之罪，后来被她的真情和胆识打动，转而决定帮她。
公主设下巧计，在父皇面前引他先许下赦免之意，再让素珍上殿坦白真相。皇帝金口已开，不便反悔，只得赦免素珍，收为御妹，并下旨释放李兆廷，成全了冯、李二人的婚姻，公主也另得良缘。全剧以喜剧笔调歌颂了女性的智慧与勇气，严凤英主演的同名电影让它家喻户晓。' WHERE name = '女驸马';
UPDATE opera SET synopsis = '相传汉代丹阳书生董永家境贫寒，父亲去世后无钱安葬，只得卖身到傅员外家为奴三年。天宫里的七仙女在凌虚台上俯瞰人间，见董永忠厚孝顺，心生爱慕，不顾天规偷偷下凡。
七仙女在董永去傅家的路上拦住他，几番试探之后，表明愿与他结为夫妻。董永自觉贫苦，再三推辞。七仙女便请路旁的老槐树开口作媒、土地公作证，两人在槐荫树下拜堂成亲，一同到傅家做工。
傅员外有意刁难，要七仙女一夜织成十匹锦绢，织不成就把董永的工期从三年加到六年，织成了便改为百日。七仙女请众位姐姐下凡相助，一夜之间织成十匹云锦，工期于是缩短为百日。百日期满，夫妻俩欢欢喜喜回家，一路唱着「树上的鸟儿成双对，绿水青山带笑颜」，憧憬着男耕女织的日子。
走到槐荫树下，玉帝得知七女私自下凡，派天将传旨，命她午时三刻返回天庭，否则就要加害董永。七仙女为保丈夫性命，只好忍痛说出真相，并告诉董永自己已有身孕，嘱咐他来年在槐荫树下等候接子。夫妻生离死别，七仙女含泪飞升而去。' WHERE name = '天仙配';
UPDATE opera SET synopsis = '北魏时期，北方边境屡遭侵扰，朝廷紧急征兵，军帖上写着花弧的名字。花弧年迈多病，儿子年纪尚幼，全家愁眉不展。女儿花木兰自幼随父习武，决心女扮男装，替父从军。父母起初不肯答应，木兰当场与父亲比试武艺，终于说服了二老。
木兰辞别家人，跋山涉水奔赴边关。行军路上，有同伴抱怨当兵辛苦，还说女子只会在家享清闲。木兰慷慨唱出「刘大哥讲话理太偏，谁说女子享清闲」，列举妇女纺线织布、做军衣军鞋的辛劳，最后一句「谁说女子不如男」，说得众人心服口服。
在军中，木兰隐瞒身份，与将士同甘共苦。她屡出奇谋，冲锋陷阵，立下赫赫战功，从普通士兵一路升为将军。
征战十二年，边关平定，元帅要奏请朝廷为她封官。木兰婉拒封赏，只求一匹快马回乡侍奉父母。回到家中，她换回女装，前来探望的战友这才惊觉，朝夕相处多年的花将军竟是女儿身。此剧是豫剧大师常香玉的代表作，抗美援朝期间她带领剧社巡回义演此剧，为志愿军捐献了一架战斗机。' WHERE name = '花木兰';
UPDATE opera SET synopsis = '北宋年间，西夏兴兵犯境，边关告急。此时杨家将因受朝廷冷落，已回归故里二十余年。宋王在京城校场比武选帅，穆桂英的一双儿女杨文广、杨金花进京打探消息，也来到校场观看。
奸臣王强之子王伦仗势夺魁，杨文广不服，上台与他比武，一刀将王伦斩于马下。宋王查问之下，得知他们是杨家后人，大喜过望，当即把帅印交给兄妹二人带回，命穆桂英挂帅出征。
兄妹俩兴冲冲捧印回府，穆桂英却想起朝廷的薄情寡义：杨家世代忠良，为国捐躯者不计其数，太平时遭受冷落，危难时才被想起。她心中愤懑，不肯接印。佘太君以国家大义相劝，指出杨家保的是大宋江山和黎民百姓。
穆桂英听到校场传来的聚将鼓声，回想起当年大破天门阵的英雄往事，一腔报国热血重新燃起，唱出脍炙人口的「辕门外三声炮」唱段，毅然挂帅，率领杨家儿郎和三军出征，保卫边疆。豫剧版由马金凤主演，京剧版则是梅兰芳晚年的代表作。' WHERE name = '穆桂英挂帅';
UPDATE opera SET synopsis = '峨眉山上修炼千年的白蛇白素贞与青蛇小青，向往人间生活，化作人形来到杭州西湖。清明时节游湖遇雨，白素贞在断桥边与书生许仙相遇，借伞结缘，后来结为夫妻，在镇江开设保和堂药铺，治病救人。
金山寺的法海和尚认定白素贞是妖，多次挑拨。端午节，许仙听信法海的话，劝白素贞饮下雄黄酒，她酒后现出原形，许仙当场被吓死。白素贞不顾身怀有孕，冒死前往仙山盗取灵芝仙草，与守山仙童拼死鏖战，终于感动南极仙翁，取回仙草救活了许仙。
法海又把许仙骗到金山寺软禁起来。白素贞和小青前去索夫不成，怒而率领水族「水漫金山」，与法海和天兵天将大战一场，因动了胎气败退。许仙逃出金山寺，在西湖断桥与白、青二人重逢。小青怒不可遏，要杀许仙，白素贞念及夫妻情分加以劝阻，三人重归于好。
白素贞产下儿子刚满月，法海便用金钵将她收走，镇压在雷峰塔下。多年以后，小青修炼得道，火烧雷峰塔，救出白素贞（另有版本是其子许仕林高中状元后祭塔救母）。川剧版尤以「变脸」「喷火」等特技著称，把神话色彩和川剧绝活融为一体。' WHERE name = '白蛇传';
UPDATE opera SET synopsis = '相传宋代，刘丞相的女儿刘翠屏到了婚嫁之年，在彩楼上抛绣球择婿。楼下王孙公子云集，翠屏却看中了衣衫褴褛、气度不凡的穷书生吕蒙正，把绣球抛中了他。
刘丞相嫌吕蒙正贫贱，逼女儿悔婚。翠屏执意不从，被父亲赶出家门。她脱下华服，随吕蒙正住进城外破旧的寒窑，荆钗布裙，安贫度日。吕蒙正每天到寺院赶斋充饥，却常遭僧人冷眼，受尽屈辱。
一个大雪天，吕蒙正空手而归，看见窑前雪地上有男人的脚印，疑心妻子不贞，冷言冷语地讥讽她。翠屏一边辩白，一边拉他细看脚印的来去方向，最后弄清是娘家派人送米送柴时留下的，误会冰释，夫妻和好如初。这一折《评雪辨踪》诙谐生动，是川剧小生、小旦的经典折子戏。
后来吕蒙正发愤苦读，进京赶考，高中状元，衣锦还乡。翠屏多年守贫不移的情义终得回报，刘丞相也悔悟前非，一家团圆。全剧赞美了患难夫妻不嫌贫贱、相濡以沫的真情。' WHERE name = '彩楼记';
UPDATE opera SET synopsis = '唐代宗年间，汾阳王郭子仪平定安史之乱，功勋卓著。代宗把爱女升平公主下嫁给郭子仪的第六子郭暧。郭子仪寿诞之日，儿子儿媳纷纷前来拜寿，唯独公主自恃身份尊贵，不肯来向公公跪拜祝寿。
寿堂上众兄嫂成双成对，只有郭暧孤身一人，受到兄弟们的取笑，脸上无光。他回宫质问公主，公主出言不逊，用君臣之礼压他。郭暧怒不可遏，说出「你倚仗你父亲是皇帝吗？我父亲是不屑做皇帝」之类的气话，还动手打了公主。
公主哭着回宫向父皇母后告状，要求严惩驸马。郭子仪得知儿子闯下大祸，惊恐万分，亲自把郭暧绑上金殿请罪。
唐代宗深明大义，非但没有怪罪，反而用「不痴不聋，不作家翁」宽慰郭子仪，还给郭暧加官晋爵；皇后则一面哄劝女儿，一面教导她要孝敬公婆。在帝后的调解下，小夫妻重归于好，君臣更加和睦。《打金枝》是晋剧的看家戏，皇后劝女的大段唱腔尤为著名。' WHERE name = '打金枝';
UPDATE opera SET synopsis = '北宋时，宋辽金沙滩一战，杨家将死伤惨重，杨继业的第四子杨延辉（四郎）被辽军俘虏。他隐姓埋名，改名「木易」，因相貌堂堂、才华出众，被萧太后招为驸马，与铁镜公主成婚，转眼已过了十五年。
这一年，辽将萧天佐摆下天门阵，宋营佘太君亲自押送粮草来到雁门关外。四郎得知消息，思母心切，在宫中坐立不安，长吁短叹，唱出「杨延辉坐宫院自思自叹」。铁镜公主几番猜测，终于问出了他的真实身份。公主深明大义，答应帮他过关见母，但要他一夜即回，并设法从母后那里骗来令箭。
四郎持令箭出关，夜闯宋营时被巡营的侄儿杨宗保当作奸细擒获。见到六弟杨延昭，兄弟相认；拜见老母佘太君，母子抱头痛哭；又与苦守十五年的原配四夫人相会。正当一家人悲喜交集，更鼓响起，四郎想起与公主的约定，只得忍痛辞别。
四郎回营时被辽兵拿住，萧太后大怒，下令将他斩首。铁镜公主抱着孩子苦苦哀求，两位国舅也在一旁说情，萧太后终于回心转意，赦免了四郎。全剧唱腔繁多，「坐宫」「见娘」「回令」等折子都是京剧老生、青衣的必学之作。' WHERE name = '四郎探母';
UPDATE opera SET synopsis = '三国时，蜀汉丞相诸葛亮出兵北伐。魏国派司马懿领兵抵御，诸葛亮命参军马谡镇守咽喉要地街亭，以王平为副将，临行前再三叮嘱要靠山近水安营。马谡自恃熟读兵书，不听劝告，执意在山顶扎营，结果被魏军切断水源，大败而逃，街亭失守。
街亭一失，司马懿率十五万大军乘胜直扑西城。此时诸葛亮的兵马都已派出，城中只剩一些老弱残兵，危在旦夕。诸葛亮临危不乱，下令大开四门，让老军扮作百姓洒扫街道，自己带着两名琴童登上城楼，焚香抚琴。
司马懿兵临城下，只见城门大开，诸葛亮神态自若，唱着「我正在城楼观山景，耳听得城外乱纷纷」，琴音丝毫不乱。司马懿生性多疑，又素知诸葛亮一生谨慎、从不弄险，断定城中必有埋伏，不顾儿子司马昭劝阻，下令退兵。
魏军退走后，赵云率兵赶回，西城转危为安。诸葛亮回到汉中，挥泪斩马谡以正军法，并上表自请贬职。这出戏常与《失街亭》《斩马谡》连演，合称《失空斩》，是京剧老生行当的看家戏。' WHERE name = '空城计';
UPDATE opera SET synopsis = '北宋时，三关上将焦赞因怒杀奸臣王钦若的女婿谢金吾，被发配沙门岛。元帅杨延昭担心他途中遭人暗害，派部将任堂惠暗中跟随保护。
解差押着焦赞投宿三岔口的一家小店。店主刘利华是位侠义之士，素来敬重焦赞，暗中打算相救。任堂惠随后也来投宿，刘利华见他行迹可疑，误以为他是奸臣派来行刺焦赞的刺客，决定夜里将他除掉。
夜深人静，刘利华摸黑潜入任堂惠的房间，两人在漆黑之中展开一场激烈搏斗。舞台上灯火通明，演员却要表演出伸手不见五指的效果：二人或屏息摸索，或擦肩而过，或刀锋相交，翻扑跌打，险象环生，又不时因为「看不见」而闹出笑话。
打斗声惊醒了焦赞，刘利华的妻子也持灯赶来。灯光一亮，焦赞认出任堂惠，大家这才知道是一场误会，握手言和，一同保护焦赞上路。此剧几乎没有唱段，全靠武打和身段表演，是京剧短打武戏的代表作，曾多次出国演出，深受各国观众喜爱。' WHERE name = '三岔口';
UPDATE opera SET synopsis = '明朝嘉靖年间，奸相严嵩专权，其党羽横行乡里。河南确山县新任知县唐成，官居七品，人称「芝麻官」。他为官清廉，性情诙谐，一上任就立志为百姓办实事。
当地有一位诰命夫人，仗着自己是严嵩的干女儿，嚣张跋扈。她为了攀附权贵，逼迫林家姑娘林秀英悔婚改嫁，秀英不从，诰命竟设计陷害，酿成一桩人命冤案。苦主告到县衙，唐成决心审理此案。
诰命夫人有恃无恐，大闹公堂，搬出严嵩来压人，县衙上下无不畏惧。唐成却毫不退缩，一面周旋，一面巧施计谋，搜集证据，让诰命的罪行无从抵赖。他在堂上说出了那句流传至今的名言：「当官不与民做主，不如回家卖红薯。」
在正直官员的支持下，唐成顶住压力，秉公断案，将诰命夫人依法治罪，为林家洗清冤屈，百姓无不称快。剧中唐成以丑角应工，语言幽默，表演夸张又不失分寸，牛得草的表演使这个人物深入人心。' WHERE name = '七品芝麻官';
UPDATE opera SET synopsis = '1946年冬，东北解放战争初期，国民党残部与土匪勾结，盘踞在牡丹江一带的林海雪原中。匪首座山雕占据险要的威虎山，烧杀抢掠，祸害百姓。解放军某部参谋长少剑波率领一支剿匪小分队深入深山，决心拔掉这颗毒瘤。
小分队在夹皮沟一带发动群众，从常猎户和女儿常宝口中了解匪情。侦察排长杨子荣活捉了土匪联络副官栾平，得知座山雕一直想得到一张「联络图」。小分队决定由杨子荣假扮土匪「胡彪」，以献图为名打入匪巢。
杨子荣孤身一人策马穿越林海雪原，途中打死猛虎，唱出「穿林海，跨雪原，气冲霄汉」的著名唱段。到了威虎山，他沉着应对座山雕的盘问和「黑话」考验，献上联络图，赢得信任，被封为「老九」。不料栾平逃脱后也上了山，当面指认杨子荣，杨子荣临危不乱，巧妙反诘，让座山雕反而怀疑栾平，将他处决。
座山雕五十大寿，大摆「百鸡宴」。杨子荣设法把匪巢的地形和布防情报送下山去。除夕夜，小分队踏雪攀崖，奇袭威虎山，与杨子荣里应外合，在百鸡宴上将座山雕和匪众一网打尽。此剧根据曲波的长篇小说《林海雪原》改编，是现代京剧的代表作之一。' WHERE name = '智取威虎山';

-- 资料来源说明（新增剧目由后端启动时从 seed/operas.json 自动导入，见 OperaSeedLoader）
UPDATE opera SET source = '据剧目通行演出本与公开资料整理（AI 辅助编写，建议人工核对）' WHERE (source IS NULL OR source = '')
  AND name IN ('霸王别姬', '贵妃醉酒', '牡丹亭', '长生殿', '桃花扇', '红楼梦', '梁山伯与祝英台', '西厢记', '女驸马', '天仙配', '花木兰', '穆桂英挂帅', '白蛇传', '彩楼记', '打金枝', '四郎探母', '空城计', '三岔口', '七品芝麻官', '智取威虎山');

-- 剧目资料勘误：作者一栏统一为编剧/改编者，修正朝代
UPDATE opera SET era = '汉代', author = '陆洪非（改编）' WHERE name = '天仙配';
UPDATE opera SET author = '徐进、桑弧（改编）' WHERE name = '梁山伯与祝英台';
UPDATE opera SET author = '宋词（改编）' WHERE name = '穆桂英挂帅';
UPDATE opera SET author = '陈宪章、王景中（编剧）' WHERE name = '花木兰';

-- 昵称与用户名保持一致（同步存量数据；新注册/改用户名/改资料均自动同步）
UPDATE user SET nickname = username WHERE nickname IS NULL OR nickname <> username;

SET FOREIGN_KEY_CHECKS = 1;
