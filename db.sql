-- =============================================================
-- GoodsLoop 校园闲置物品共享与循环利用系统 数据库脚本
-- 适用：MySQL 8.0+
-- 字符集：utf8mb4 / InnoDB
-- 说明：脚本可重复执行，包含建库、建表、索引、外键与初始化数据
-- =============================================================

DROP DATABASE IF EXISTS `goodsloop`;
CREATE DATABASE `goodsloop` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `goodsloop`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `handover_record`;
DROP TABLE IF EXISTS `handover_staff`;
DROP TABLE IF EXISTS `admin_operation_log`;
DROP TABLE IF EXISTS `borrow_review`;
DROP TABLE IF EXISTS `user_notification`;
DROP TABLE IF EXISTS `item_favorite`;
DROP TABLE IF EXISTS `abnormal_record`;
DROP TABLE IF EXISTS `borrow_record`;
DROP TABLE IF EXISTS `share_item`;
DROP TABLE IF EXISTS `item_category`;
DROP TABLE IF EXISTS `sys_user`;

-- -------------------------------------------------------------
-- 1. 用户表
-- -------------------------------------------------------------
CREATE TABLE `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    `password`    VARCHAR(64)  NOT NULL COMMENT '密码（MD5）',
    `real_name`   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    `student_no`  VARCHAR(30)  DEFAULT NULL COMMENT '学号',
    `id_card`     VARCHAR(18)  DEFAULT NULL COMMENT '身份证号',
    `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    `role`        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT-学生，ADMIN-管理员，HANDOVER-交接员',
    `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    `token_version` INT          NOT NULL DEFAULT 0 COMMENT '令牌版本，重置密码或禁用时递增',
    `create_time`   DATETIME     NOT NULL COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_student_no` (`student_no`),
    UNIQUE KEY `uk_id_card` (`id_card`),
    KEY `idx_role` (`role`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- -------------------------------------------------------------
-- 2. 物品分类表
-- -------------------------------------------------------------
CREATE TABLE `item_category` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
    `icon`        VARCHAR(50) DEFAULT NULL COMMENT '图标标识',
    `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序号',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `create_time` DATETIME    NOT NULL COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品分类表';

-- -------------------------------------------------------------
-- 3. 共享物品表（关联 sys_user、item_category）
-- -------------------------------------------------------------
CREATE TABLE `share_item` (
    `id`              BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `owner_id`        BIGINT         NOT NULL COMMENT '物主ID',
    `category_id`     BIGINT         NOT NULL COMMENT '分类ID',
    `title`           VARCHAR(100)   NOT NULL COMMENT '物品名称',
    `description`     VARCHAR(1000)  DEFAULT NULL COMMENT '物品描述',
    `cover_image`     VARCHAR(500)   DEFAULT NULL COMMENT '封面图',
    `condition_level` TINYINT        NOT NULL DEFAULT 3 COMMENT '成色：1-全新，2-良好，3-一般，4-有使用痕迹',
    `deposit`         DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '押金（仅展示）',
    `item_value`      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '物品价值（仅展示）',
    `borrow_note`     VARCHAR(500)   DEFAULT NULL COMMENT '可借说明',
    `pickup_location` VARCHAR(100)   DEFAULT NULL COMMENT '默认取还地点',
    `status`          TINYINT        NOT NULL DEFAULT 0 COMMENT '状态：0-待审核，1-可借，2-借出中，3-已下架，4-已驳回',
    `audit_remark`    VARCHAR(255)   DEFAULT NULL COMMENT '审核意见',
    `borrow_count`    INT            NOT NULL DEFAULT 0 COMMENT '累计借出次数',
    `deleted`         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    `create_time`     DATETIME       NOT NULL COMMENT '创建时间',
    `update_time`     DATETIME       NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`),
    KEY `idx_category` (`category_id`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_item_owner` FOREIGN KEY (`owner_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_item_category` FOREIGN KEY (`category_id`) REFERENCES `item_category` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '共享物品表';

-- -------------------------------------------------------------
-- 4. 借用记录表（预约 + 借出 + 归还，关联物品与双方用户）
-- -------------------------------------------------------------
CREATE TABLE `borrow_record` (
    `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `item_id`            BIGINT       NOT NULL COMMENT '物品ID',
    `owner_id`           BIGINT       NOT NULL COMMENT '物主ID',
    `borrower_id`        BIGINT       NOT NULL COMMENT '借用人ID',
    `start_time`         DATETIME     NOT NULL COMMENT '预约开始时间',
    `end_time`           DATETIME     NOT NULL COMMENT '预约结束时间',
    `actual_return_time` DATETIME     DEFAULT NULL COMMENT '实际归还时间',
    `handover_code`      VARCHAR(6)    DEFAULT NULL COMMENT '交接码',
    `handover_location`  VARCHAR(100)  DEFAULT NULL COMMENT '交接地点快照',
    `status`             TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0-待借出，1-借用中，2-已归还，3-已取消，4-已驳回，5-待确认归还',
    `remark`             VARCHAR(500) DEFAULT NULL COMMENT '借用备注',
    `cancel_reason`      VARCHAR(255) DEFAULT NULL COMMENT '取消/驳回原因',
    `create_time`        DATETIME     NOT NULL COMMENT '创建时间',
    `update_time`        DATETIME     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_item_status_time` (`item_id`, `status`, `start_time`, `end_time`),
    KEY `idx_borrower` (`borrower_id`),
    KEY `idx_owner_record` (`owner_id`),
    KEY `idx_status_time` (`status`, `start_time`),
    CONSTRAINT `fk_record_item` FOREIGN KEY (`item_id`) REFERENCES `share_item` (`id`),
    CONSTRAINT `fk_record_owner` FOREIGN KEY (`owner_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_record_borrower` FOREIGN KEY (`borrower_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '借用记录表';

-- 校园服务站交接员及交接记录
CREATE TABLE `handover_staff` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL COMMENT '交接员姓名',
    `station`     VARCHAR(100) NOT NULL COMMENT '校园服务站',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1-启用，0-停用',
    `create_time` DATETIME     NOT NULL,
    `update_time` DATETIME     NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '交接员档案';

CREATE TABLE `handover_record` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT,
    `borrow_id`      BIGINT       NOT NULL,
    `staff_id`       BIGINT       NOT NULL,
    `staff_name`     VARCHAR(50)  NOT NULL COMMENT '交接员姓名快照',
    `station`        VARCHAR(100) NOT NULL COMMENT '服务站快照',
    `item_title`     VARCHAR(100) NOT NULL COMMENT '物品名称快照',
    `action`         VARCHAR(10)  NOT NULL COMMENT 'LEND-借出，RETURN-归还',
    `condition_note` VARCHAR(500) NOT NULL COMMENT '物品检查情况',
    `create_time`    DATETIME     NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_handover_borrow_action` (`borrow_id`, `action`),
    KEY `idx_handover_staff` (`staff_id`),
    CONSTRAINT `fk_handover_borrow` FOREIGN KEY (`borrow_id`) REFERENCES `borrow_record` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_handover_staff` FOREIGN KEY (`staff_id`) REFERENCES `handover_staff` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品交接记录';

-- -------------------------------------------------------------
-- 5. 异常记录表（关联借用记录、物品、上报人）
-- -------------------------------------------------------------
CREATE TABLE `abnormal_record` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `borrow_id`     BIGINT        NOT NULL COMMENT '借用记录ID',
    `item_id`       BIGINT        NOT NULL COMMENT '物品ID',
    `user_id`       BIGINT        NOT NULL COMMENT '上报人ID',
    `responsible_user_id` BIGINT   DEFAULT NULL COMMENT '责任方用户ID，管理员处理时判定',
    `type`          TINYINT       NOT NULL COMMENT '异常类型：1-损坏，2-丢失，3-逾期，4-其他',
    `description`   VARCHAR(1000) NOT NULL COMMENT '异常描述',
    `images`        VARCHAR(1000) DEFAULT NULL COMMENT '异常图片，多个以逗号分隔',
    `handle_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '处理状态：0-待处理，1-已处理',
    `handle_remark` VARCHAR(500)  DEFAULT NULL COMMENT '处理说明',
    `create_time`   DATETIME      NOT NULL COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_borrow` (`borrow_id`),
    KEY `idx_item` (`item_id`),
    KEY `idx_handle_status` (`handle_status`),
    KEY `idx_responsible` (`responsible_user_id`),
    CONSTRAINT `fk_abnormal_borrow` FOREIGN KEY (`borrow_id`) REFERENCES `borrow_record` (`id`),
    CONSTRAINT `fk_abnormal_item` FOREIGN KEY (`item_id`) REFERENCES `share_item` (`id`),
    CONSTRAINT `fk_abnormal_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '异常记录表';

-- -------------------------------------------------------------
-- 6. 归还评价表（借用双方互相评价）
-- -------------------------------------------------------------
CREATE TABLE `borrow_review` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `borrow_id`       BIGINT       NOT NULL COMMENT '借用记录ID',
    `reviewer_id`     BIGINT       NOT NULL COMMENT '评价人ID',
    `target_user_id`  BIGINT       NOT NULL COMMENT '被评价人ID',
    `rating`          TINYINT      NOT NULL COMMENT '评分：1-5',
    `content`         VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    `create_time`     DATETIME     NOT NULL COMMENT '评价时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_borrow_reviewer` (`borrow_id`, `reviewer_id`),
    KEY `idx_review_target` (`target_user_id`),
    CONSTRAINT `fk_review_borrow` FOREIGN KEY (`borrow_id`) REFERENCES `borrow_record` (`id`),
    CONSTRAINT `fk_review_reviewer` FOREIGN KEY (`reviewer_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_review_target` FOREIGN KEY (`target_user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '归还评价表';

-- -------------------------------------------------------------
-- 7. 管理员操作日志
-- -------------------------------------------------------------
CREATE TABLE `admin_operation_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `admin_id`    BIGINT       NOT NULL COMMENT '管理员ID',
    `admin_name`  VARCHAR(50)  NOT NULL COMMENT '管理员名称快照',
    `action`      VARCHAR(50)  NOT NULL COMMENT '操作动作',
    `target_type` VARCHAR(30)  NOT NULL COMMENT '目标类型',
    `target_id`   BIGINT       DEFAULT NULL COMMENT '目标ID',
    `detail`      VARCHAR(500) DEFAULT NULL COMMENT '操作详情',
    `create_time` DATETIME     NOT NULL COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_log_admin_time` (`admin_id`, `create_time`),
    KEY `idx_log_action` (`action`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理员操作日志表';

-- -------------------------------------------------------------
-- 8. 物品收藏表（用户与物品多对多）
-- -------------------------------------------------------------
CREATE TABLE `item_favorite` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT   NOT NULL COMMENT '收藏人ID',
    `item_id`     BIGINT   NOT NULL COMMENT '物品ID',
    `create_time` DATETIME NOT NULL COMMENT '收藏时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_item` (`user_id`, `item_id`),
    KEY `idx_favorite_item` (`item_id`),
    KEY `idx_favorite_user_time` (`user_id`, `create_time`),
    CONSTRAINT `fk_favorite_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_favorite_item` FOREIGN KEY (`item_id`) REFERENCES `share_item` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品收藏表';

-- -------------------------------------------------------------
-- 7. 站内通知表
-- -------------------------------------------------------------
CREATE TABLE `user_notification` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT       NOT NULL COMMENT '接收人ID',
    `type`         VARCHAR(32)  NOT NULL COMMENT '通知类型',
    `title`        VARCHAR(100) NOT NULL COMMENT '通知标题',
    `content`      VARCHAR(500) NOT NULL COMMENT '通知内容',
    `related_type` VARCHAR(32)  DEFAULT NULL COMMENT '关联业务类型：ITEM/BORROW/ABNORMAL',
    `related_id`   BIGINT       DEFAULT NULL COMMENT '关联业务ID',
    `read_status`  TINYINT      NOT NULL DEFAULT 0 COMMENT '阅读状态：0-未读，1-已读',
    `create_time`  DATETIME     NOT NULL COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_notification_user_read` (`user_id`, `read_status`, `create_time`),
    CONSTRAINT `fk_notification_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内通知表';

-- -------------------------------------------------------------
-- 初始化数据
-- 初始密码均为 123456，MD5：e10adc3949ba59abbe56e057f20f883e
-- 当前时间基准：2026-12
-- -------------------------------------------------------------
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `nickname`, `student_no`, `id_card`, `phone`, `email`, `avatar`, `role`, `status`, `create_time`, `update_time`) VALUES
(1, 'admin', 'e10adc3949ba59abbe56e057f20f883e', '系统管理员', '管理员', NULL, '110101198001011234', '13800000001', 'admin@campus.edu', NULL, 'ADMIN', 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(2, 'lisiyuan', 'e10adc3949ba59abbe56e057f20f883e', '李思远', '思远', '2021001', '110101200101011235', '13800000002', 'lisiyuan@campus.edu', NULL, 'STUDENT', 1, '2026-06-02 10:12:00', '2026-06-02 10:12:00'),
(3, 'wangyutong', 'e10adc3949ba59abbe56e057f20f883e', '王雨桐', '雨桐', '2021002', '110101200102021236', '13800000003', 'wangyutong@campus.edu', NULL, 'STUDENT', 1, '2026-06-03 11:20:00', '2026-06-03 11:20:00'),
(4, 'chenhaoran', 'e10adc3949ba59abbe56e057f20f883e', '陈浩然', '浩然', '2021003', '110101200103031237', '13800000004', 'chenhaoran@campus.edu', NULL, 'STUDENT', 1, '2026-06-04 14:05:00', '2026-06-04 14:05:00'),
(5, 'zhaomin', 'e10adc3949ba59abbe56e057f20f883e', '赵敏', '小敏', '2021004', '110101200104041238', '13800000005', 'zhaomin@campus.edu', NULL, 'STUDENT', 1, '2026-06-05 16:40:00', '2026-06-05 16:40:00'),
(6, 'handover', 'e10adc3949ba59abbe56e057f20f883e', '交接员', '交接员', NULL, NULL, '13800000006', 'handover@campus.edu', NULL, 'HANDOVER', 1, '2026-06-06 09:00:00', '2026-06-06 09:00:00');

INSERT INTO `item_category` (`id`, `name`, `icon`, `sort`, `status`, `create_time`, `update_time`) VALUES
(1, '数码设备', 'Camera', 1, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(2, '图书教材', 'Reading', 2, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(3, '运动器材', 'Basketball', 3, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(4, '生活用品', 'House', 4, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(5, '乐器音响', 'Headset', 5, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(6, '实验工具', 'Tools', 6, 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00');

INSERT INTO `share_item` (`id`, `owner_id`, `category_id`, `title`, `description`, `cover_image`, `condition_level`, `deposit`, `item_value`, `borrow_note`, `status`, `audit_remark`, `borrow_count`, `deleted`, `create_time`, `update_time`) VALUES
(1, 2, 1, '索尼 A7M3 微单相机', '全画幅微单，含 28-70 套头、两块电池与充电器，适合社团活动与毕业拍摄。', 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=800&q=80', 2, 300.00, 8600.00, '仅限校内借用，借用期间请勿转借他人，雨天请做好防潮。', 1, '审核通过', 2, 0, '2026-06-20 09:30:00', '2026-11-01 10:00:00'),
(2, 2, 1, '佳能 50mm f/1.8 定焦镜头', '大光圈人像镜头，配 UV 镜与收纳袋，成色良好。', 'https://images.unsplash.com/photo-1617005082133-548c4dd27f35?w=800&q=80', 2, 100.00, 850.00, '请勿在沙尘环境更换镜头，归还时请擦拭镜身。', 2, '审核通过', 1, 0, '2026-06-21 10:00:00', '2026-11-28 09:10:00'),
(3, 3, 2, '高等数学（同济第七版）上下册', '教材保存完好，含少量笔记，适合期末复习。', 'https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=800&q=80', 3, 0.00, 68.00, '借期建议不超过 30 天，请勿折页。', 1, '审核通过', 1, 0, '2026-06-25 14:20:00', '2026-09-01 08:00:00'),
(4, 4, 3, '尤尼克斯羽毛球拍双拍套装', '含两支球拍、三个球与拍包，适合日常约球。', 'https://images.unsplash.com/photo-1626224583764-f87db24ac4ea?w=800&q=80', 2, 20.00, 320.00, '断线需照价赔偿，请使用室内场地。', 1, '审核通过', 1, 0, '2026-06-28 16:10:00', '2026-12-01 09:00:00'),
(5, 5, 1, '极米便携投影仪', '1080P 便携投影，含 HDMI 线与遥控器，适合班会与宿舍观影。', 'https://images.unsplash.com/photo-1478720568477-152d9b164e26?w=800&q=80', 2, 200.00, 2600.00, '请勿直视镜头，使用后请等待散热完成再收纳。', 0, NULL, 0, 0, '2026-12-01 19:30:00', '2026-12-01 19:30:00'),
(6, 3, 5, '尤克里里 23 寸单板', '桃花芯单板尤克里里，配琴包与变调夹，音准良好。', 'https://images.unsplash.com/photo-1621368286550-f54551f39b91?w=800&q=80', 3, 50.00, 480.00, '请避免暴晒与潮湿，归还前请放松琴弦。', 1, '审核通过', 1, 0, '2026-07-02 11:40:00', '2026-07-20 18:00:00'),
(7, 4, 4, '折叠露营车', '承重 80kg，折叠后可放入宿舍储物间，适合搬运行李。', 'https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?w=800&q=80', 3, 30.00, 260.00, '请勿超载，雨天使用后请擦干车架。', 3, '审核通过', 0, 0, '2026-07-05 09:00:00', '2026-12-01 09:00:00'),
(8, 5, 6, '电路实验工具箱', '含万用表、面包板、杜邦线与常用电阻电容，适合电子类课程。', 'https://images.unsplash.com/photo-1581092160562-40aa08e78837?w=800&q=80', 2, 80.00, 520.00, '元器件请按格位归还，缺失需补齐。', 2, '审核通过', 1, 0, '2026-07-10 15:00:00', '2026-11-01 09:00:00'),
(9, 2, 1, 'Kindle Paperwhite 4', '8G 墨水屏阅读器，含保护套，续航良好。', 'https://images.unsplash.com/photo-1592496431122-2349e0fbc666?w=800&q=80', 2, 50.00, 600.00, '请勿刷机，归还前请退出个人账号。', 1, '审核通过', 0, 0, '2026-07-18 10:30:00', '2026-12-01 09:00:00'),
(10, 3, 3, '斯伯丁 7 号篮球', '室内外两用，气密性良好。', 'https://images.unsplash.com/photo-1546519638-68e109498ffc?w=800&q=80', 4, 0.00, 150.00, '请勿在粗糙水泥地长时间使用。', 4, '物品图片与描述不符，请补充实拍图后重新提交', 0, 0, '2026-11-18 09:20:00', '2026-11-19 10:00:00');

UPDATE `share_item` SET `pickup_location` = '图书馆一楼大厅' WHERE `id` IN (1, 2, 3, 9);
UPDATE `share_item` SET `pickup_location` = '体育馆器材室' WHERE `id` IN (4, 10);
UPDATE `share_item` SET `pickup_location` = '学生活动中心' WHERE `id` IN (5, 6);
UPDATE `share_item` SET `pickup_location` = '宿舍区快递点' WHERE `id` IN (7, 8);

INSERT INTO `borrow_record` (`id`, `item_id`, `owner_id`, `borrower_id`, `start_time`, `end_time`, `actual_return_time`, `status`, `remark`, `cancel_reason`, `create_time`, `update_time`) VALUES
(1, 2, 2, 3, '2026-11-28 09:00:00', '2026-12-05 18:00:00', NULL, 1, '学院宣传片拍摄使用', NULL, '2026-11-26 20:15:00', '2026-11-28 09:05:00'),
(2, 1, 2, 4, '2026-10-10 09:00:00', '2026-10-12 18:00:00', '2026-10-12 17:30:00', 2, '社团秋游拍摄', NULL, '2026-10-05 12:00:00', '2026-10-12 17:30:00'),
(3, 3, 3, 2, '2026-09-01 09:00:00', '2026-09-20 18:00:00', '2026-09-18 16:20:00', 2, '期末复习', NULL, '2026-08-28 08:40:00', '2026-09-18 16:20:00'),
(4, 4, 4, 3, '2026-08-05 09:00:00', '2026-08-10 18:00:00', '2026-08-10 18:40:00', 2, '羽毛球社训练', NULL, '2026-08-01 10:10:00', '2026-08-10 18:40:00'),
(5, 6, 3, 4, '2026-07-15 09:00:00', '2026-07-20 18:00:00', '2026-07-20 17:00:00', 2, '迎新晚会排练', NULL, '2026-07-12 19:00:00', '2026-07-20 17:00:00'),
(6, 8, 5, 2, '2026-11-01 09:00:00', '2026-11-20 18:00:00', NULL, 1, '电子设计竞赛备赛', NULL, '2026-10-29 15:30:00', '2026-11-01 09:10:00'),
(7, 1, 2, 5, '2026-09-25 09:00:00', '2026-09-28 18:00:00', '2026-09-28 16:10:00', 2, '毕业照拍摄', NULL, '2026-09-20 11:00:00', '2026-09-28 16:10:00'),
(8, 9, 2, 3, '2026-12-10 09:00:00', '2026-12-15 18:00:00', NULL, 0, '寒假阅读', NULL, '2026-12-02 09:30:00', '2026-12-02 09:30:00'),
(9, 4, 4, 5, '2026-12-08 14:00:00', '2026-12-09 18:00:00', NULL, 0, '班级羽毛球赛', NULL, '2026-12-02 21:00:00', '2026-12-02 21:00:00'),
(10, 3, 3, 4, '2026-10-01 09:00:00', '2026-10-05 18:00:00', NULL, 3, '国庆复习', '行程变动，主动取消', '2026-09-28 09:00:00', '2026-09-29 10:20:00'),
(11, 6, 3, 2, '2026-09-10 09:00:00', '2026-09-12 18:00:00', NULL, 3, '社团招新表演', '物主临时需要使用', '2026-09-05 14:00:00', '2026-09-06 08:30:00'),
(12, 10, 3, 5, '2026-11-20 09:00:00', '2026-11-22 18:00:00', NULL, 4, '班级篮球赛', '物品信息不符，审核驳回', '2026-11-19 09:00:00', '2026-11-19 10:05:00');

INSERT INTO `abnormal_record` (`id`, `borrow_id`, `item_id`, `user_id`, `type`, `description`, `images`, `handle_status`, `handle_remark`, `create_time`, `update_time`) VALUES
(1, 2, 1, 4, 1, '归还时发现镜头遮光罩有轻微裂纹，已与物主确认。', NULL, 1, '借用人赔付 30 元，双方已确认。', '2026-10-12 17:40:00', '2026-10-13 09:00:00'),
(2, 6, 8, 2, 3, '已超过约定归还时间，物品仍未归还。', NULL, 0, NULL, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(3, 4, 4, 3, 1, '羽毛球拍握把胶磨损较严重。', NULL, 1, '借用人自行更换握把胶后归还。', '2026-08-10 18:45:00', '2026-08-11 10:20:00');

INSERT INTO `item_favorite` (`id`, `user_id`, `item_id`, `create_time`) VALUES
(1, 3, 1, '2026-12-02 10:00:00'),
(2, 3, 6, '2026-12-02 10:05:00'),
(3, 2, 4, '2026-12-03 09:20:00'),
(4, 4, 9, '2026-12-03 15:40:00'),
(5, 5, 1, '2026-12-04 08:30:00');

INSERT INTO `user_notification` (`id`, `user_id`, `type`, `title`, `content`, `related_type`, `related_id`, `read_status`, `create_time`, `update_time`) VALUES
(1, 2, 'ITEM_AUDIT', '物品审核通过', '你发布的《索尼 A7M3 微单相机》已通过审核，现已上架。', 'ITEM', 1, 1, '2026-11-01 10:00:00', '2026-11-01 10:05:00'),
(2, 2, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《Kindle Paperwhite 4》，时段 12-10 09:00 至 12-15 18:00，请及时处理。', 'BORROW', 8, 0, '2026-12-02 09:30:00', '2026-12-02 09:30:00'),
(3, 3, 'BORROW_LENT', '物品已借出', '物主已确认《佳能 50mm f/1.8 定焦镜头》借出，请按约定时间归还。', 'BORROW', 1, 0, '2026-11-28 09:05:00', '2026-11-28 09:05:00'),
(4, 4, 'ABNORMAL_HANDLED', '异常已处理', '你登记的异常已处理：借用人赔付 30 元，双方已确认。', 'ABNORMAL', 1, 1, '2026-10-13 09:00:00', '2026-10-13 09:00:00'),
(5, 5, 'ABNORMAL_REPORTED', '借用异常已登记', '《电路实验工具箱》的借用记录出现逾期异常，请关注归还进度。', 'ABNORMAL', 2, 0, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(6, 2, 'OVERDUE', '借用已逾期', '你借用的《电路实验工具箱》已超过约定归还时间，请尽快归还。', 'BORROW', 6, 0, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(7, 4, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《尤尼克斯羽毛球拍双拍套装》，时段 12-08 14:00 至 12-09 18:00。', 'BORROW', 9, 0, '2026-12-02 21:00:00', '2026-12-02 21:00:00');

SET FOREIGN_KEY_CHECKS = 1;

-- 校验：9 张业务表，share_item / borrow_record / abnormal_record / borrow_review / item_favorite / user_notification 共 14 个外键关联
