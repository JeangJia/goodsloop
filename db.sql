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
DROP TABLE IF EXISTS `item_comment`;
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
    `staff_id`      BIGINT        DEFAULT NULL COMMENT '交接员ID，交接工作台登记异常时记录',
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
    KEY `idx_abnormal_staff` (`staff_id`),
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
-- 9. 物品评论表（用户对物品的公开评论与回复）
-- -------------------------------------------------------------
CREATE TABLE `item_comment` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `item_id`          BIGINT       NOT NULL COMMENT '物品ID',
    `parent_id`        BIGINT       NOT NULL DEFAULT 0 COMMENT '所属顶层评论ID，0表示顶层评论',
    `user_id`          BIGINT       NOT NULL COMMENT '评论人ID',
    `reply_to_user_id` BIGINT       DEFAULT NULL COMMENT '被回复用户ID，仅回复时填写',
    `content`          VARCHAR(500) NOT NULL COMMENT '评论内容',
    `create_time`      DATETIME     NOT NULL COMMENT '评论时间',
    PRIMARY KEY (`id`),
    KEY `idx_comment_item_time` (`item_id`, `parent_id`, `create_time`),
    KEY `idx_comment_parent` (`parent_id`),
    KEY `idx_comment_user` (`user_id`),
    CONSTRAINT `fk_comment_item` FOREIGN KEY (`item_id`) REFERENCES `share_item` (`id`),
    CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_comment_reply_user` FOREIGN KEY (`reply_to_user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品评论表';

-- -------------------------------------------------------------
-- 10. 站内通知表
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

INSERT INTO `item_comment` (`id`, `item_id`, `parent_id`, `user_id`, `reply_to_user_id`, `content`, `create_time`) VALUES
(1, 8, 0, 3, NULL, '工具箱里的万用表是新的吗？做模电实验够用吗？', '2026-12-10 10:20:00'),
(2, 8, 1, 5, 3, '万用表和常用阻容都齐全，配件按格位收纳，用完记得归位～', '2026-12-10 11:05:00'),
(3, 1, 0, 4, NULL, '相机电池续航怎么样？拍毕业照一整天够用吗？', '2026-12-11 09:30:00'),
(4, 1, 3, 2, 4, '两块原装电池，正常拍摄一天没问题，借出时会充满电。', '2026-12-11 12:10:00');

INSERT INTO `user_notification` (`id`, `user_id`, `type`, `title`, `content`, `related_type`, `related_id`, `read_status`, `create_time`, `update_time`) VALUES
(1, 2, 'ITEM_AUDIT', '物品审核通过', '你发布的《索尼 A7M3 微单相机》已通过审核，现已上架。', 'ITEM', 1, 1, '2026-11-01 10:00:00', '2026-11-01 10:05:00'),
(2, 2, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《Kindle Paperwhite 4》，时段 12-10 09:00 至 12-15 18:00，请及时处理。', 'BORROW', 8, 0, '2026-12-02 09:30:00', '2026-12-02 09:30:00'),
(3, 3, 'BORROW_LENT', '物品已借出', '物主已确认《佳能 50mm f/1.8 定焦镜头》借出，请按约定时间归还。', 'BORROW', 1, 0, '2026-11-28 09:05:00', '2026-11-28 09:05:00'),
(4, 4, 'ABNORMAL_HANDLED', '异常已处理', '你登记的异常已处理：借用人赔付 30 元，双方已确认。', 'ABNORMAL', 1, 1, '2026-10-13 09:00:00', '2026-10-13 09:00:00'),
(5, 5, 'ABNORMAL_REPORTED', '借用异常已登记', '《电路实验工具箱》的借用记录出现逾期异常，请关注归还进度。', 'ABNORMAL', 2, 0, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(6, 2, 'OVERDUE', '借用已逾期', '你借用的《电路实验工具箱》已超过约定归还时间，请尽快归还。', 'BORROW', 6, 0, '2026-11-21 09:00:00', '2026-11-21 09:00:00'),
(7, 4, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《尤尼克斯羽毛球拍双拍套装》，时段 12-08 14:00 至 12-09 18:00。', 'BORROW', 9, 0, '2026-12-02 21:00:00', '2026-12-02 21:00:00');

-- -------------------------------------------------------------
-- 扩展演示数据：新增学生、分类、物品及借用/交接/评价/异常/收藏/评论/通知/日志
-- -------------------------------------------------------------

INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `nickname`, `student_no`, `id_card`, `phone`, `email`, `avatar`, `role`, `status`, `create_time`, `update_time`) VALUES
(32, 'linyue', 'e10adc3949ba59abbe56e057f20f883e', '林悦', '小悦', '2021005', '110101200105051239', '13800000007', 'linyue@campus.edu', NULL, 'STUDENT', 1, '2026-06-10 09:15:00', '2026-06-10 09:15:00'),
(33, 'zhoukaifeng', 'e10adc3949ba59abbe56e057f20f883e', '周凯风', '凯风', '2021006', '110101200106061240', '13800000008', 'zhoukaifeng@campus.edu', NULL, 'STUDENT', 1, '2026-06-11 10:20:00', '2026-06-11 10:20:00'),
(34, 'sunmengqi', 'e10adc3949ba59abbe56e057f20f883e', '孙梦琪', '梦琪', '2021007', '110101200107071241', '13800000009', 'sunmengqi@campus.edu', NULL, 'STUDENT', 1, '2026-06-12 14:40:00', '2026-06-12 14:40:00'),
(35, 'hejunyi', 'e10adc3949ba59abbe56e057f20f883e', '何俊逸', '俊逸', '2021008', '110101200108081242', '13800000010', 'hejunyi@campus.edu', NULL, 'STUDENT', 1, '2026-06-13 16:05:00', '2026-06-13 16:05:00'),
(36, 'qiaoxinru', 'e10adc3949ba59abbe56e057f20f883e', '乔欣茹', '欣茹', '2021009', '110101200109091243', '13800000011', 'qiaoxinru@campus.edu', NULL, 'STUDENT', 1, '2026-06-14 08:50:00', '2026-06-14 08:50:00');

INSERT INTO `item_category` (`id`, `name`, `icon`, `sort`, `status`, `create_time`, `update_time`) VALUES
(7, '服饰配件', 'ShoppingBag', 7, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
(8, '文具办公', 'Notebook', 8, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00');

INSERT INTO `share_item` (`id`, `owner_id`, `category_id`, `title`, `description`, `cover_image`, `condition_level`, `deposit`, `item_value`, `borrow_note`, `pickup_location`, `status`, `audit_remark`, `borrow_count`, `deleted`, `create_time`, `update_time`) VALUES
(11, 3, 2, '大学物理实验讲义（含报告模板）', '力学、电磁学与光学实验讲义，附实验报告模板与评分要点，书页平整有少量铅笔批注。', 'https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&q=80', 2, 0.00, 45.00, '请勿在讲义上使用荧光笔，可夹书签标记。', '图书馆一楼大厅', 1, '审核通过', 1, 0, '2026-12-05 10:20:00', '2026-12-08 10:00:00'),
(12, 2, 3, '迪卡侬训练跳绳', '轴承顺滑可调长度，配收纳袋，适合日常体能训练与热身。', 'https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=800&q=80', 2, 20.00, 79.00, '归还前请擦净手柄汗渍，收纳袋请一并归还。', '体育馆器材室', 1, '审核通过', 1, 0, '2026-11-25 08:40:00', '2026-11-28 09:30:00'),
(13, 4, 4, '小米台灯 Pro', '无频闪护眼台灯，三档色温、无级调光，支持 USB 供电。', 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=800&q=80', 2, 50.00, 199.00, '请勿自行拆卸灯罩，收纳时避免压折电源线。', '宿舍区快递点', 2, '审核通过', 1, 0, '2026-12-10 19:10:00', '2026-12-15 09:05:00'),
(14, 5, 6, 'Arduino 入门套件', '含 Uno 开发板、面包板、传感器模块与杜邦线，适合单片机入门与课程设计。', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=800&q=80', 2, 100.00, 420.00, '模块请按收纳格归还，接电源前先确认电压。', '宿舍区快递点', 0, NULL, 0, 0, '2026-12-22 21:30:00', '2026-12-22 21:30:00'),
(15, 4, 1, '罗技 M720 无线鼠标', '支持蓝牙与优联双模，可同时切换三台设备，滚轮支持横向滚动。', 'https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?w=800&q=80', 2, 60.00, 299.00, '请使用自带接收器或蓝牙连接，归还时请一并交回接收器。', '宿舍区快递点', 2, '审核通过', 1, 0, '2026-12-15 20:30:00', '2026-12-20 09:05:00'),
(16, 5, 5, '小蜜蜂便携扩音器', '有线腰挂式扩音器，声音清晰续航久，适合社团招新与班级活动。', 'https://images.unsplash.com/photo-1590602847861-f357a9332bbc?w=800&q=80', 3, 30.00, 128.00, '请勿长时间满音量使用，归还时请检查电池仓。', '学生活动中心', 1, '审核通过', 1, 0, '2026-12-03 15:20:00', '2026-12-07 16:50:00'),
(17, 3, 7, '通勤双肩包', '防泼水面料，15.6 寸电脑隔层，背负舒适，适合上课通勤与短途出行。', 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=800&q=80', 2, 30.00, 159.00, '请勿过载，归还前请清空夹层物品。', '学生活动中心', 1, '审核通过', 0, 0, '2026-12-13 11:30:00', '2026-12-15 10:40:00'),
(18, 2, 2, '线性代数辅导讲义', '知识点梳理与期末真题解析，适合期末冲刺复习。', 'https://images.unsplash.com/photo-1512820790803-83ca734da794?w=800&q=80', 2, 0.00, 38.00, '请保持书页整洁，不建议在书上直接书写。', '图书馆一楼大厅', 1, '审核通过', 0, 0, '2026-12-20 14:10:00', '2026-12-20 15:00:00'),
(19, 4, 1, '机械键盘（青轴 87 键）', '87 键紧凑布局，青轴段落感明显，键线分离设计。', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=800&q=80', 3, 80.00, 359.00, '请勿进水，使用后请将键盘线一并归还。', '宿舍区快递点', 3, '审核通过', 0, 0, '2026-12-06 18:20:00', '2026-12-10 16:00:00'),
(20, 5, 3, '羽毛球手胶与护腕套装', '三条装手胶与两只护腕，全新未拆封。', 'https://images.unsplash.com/photo-1461896836934-ffe607ba8211?w=800&q=80', 1, 10.00, 25.00, '全新品，请确认尺码后预约。', '体育馆器材室', 4, '描述与图片不一致，请补充实拍图后重新提交', 0, 0, '2026-12-12 10:20:00', '2026-12-13 11:15:00');

INSERT INTO `borrow_record` (`id`, `item_id`, `owner_id`, `borrower_id`, `start_time`, `end_time`, `actual_return_time`, `handover_code`, `handover_location`, `status`, `remark`, `cancel_reason`, `create_time`, `update_time`) VALUES
(28, 15, 4, 3, '2026-12-20 09:00:00', '2026-12-27 18:00:00', NULL, '482915', '宿舍区快递点', 1, '课程设计外设使用', NULL, '2026-12-19 20:10:00', '2026-12-20 09:05:00'),
(29, 11, 3, 5, '2026-12-10 09:00:00', '2026-12-16 18:00:00', '2026-12-15 16:40:00', '173046', '图书馆一楼大厅', 2, '大学物理实验复习', NULL, '2026-12-09 10:20:00', '2026-12-15 16:40:00'),
(30, 12, 2, 4, '2026-12-01 09:00:00', '2026-12-08 18:00:00', '2026-12-08 17:20:00', '860254', '体育馆器材室', 2, '晨跑打卡', NULL, '2026-11-30 09:15:00', '2026-12-08 17:20:00'),
(31, 13, 4, 2, '2026-12-15 09:00:00', '2026-12-22 18:00:00', NULL, '539187', '宿舍区快递点', 5, '期末复习夜读', NULL, '2026-12-14 21:00:00', '2026-12-22 20:15:00'),
(32, 18, 2, 3, '2026-12-26 09:00:00', '2026-12-30 18:00:00', NULL, NULL, '图书馆一楼大厅', 0, '期末线代复习', NULL, '2026-12-22 15:30:00', '2026-12-22 15:30:00'),
(33, 16, 5, 4, '2026-12-18 09:00:00', '2026-12-20 18:00:00', NULL, NULL, '学生活动中心', 3, '社团招新宣讲', '时间冲突，主动取消', '2026-12-16 11:00:00', '2026-12-17 08:40:00'),
(34, 11, 3, 2, '2026-12-05 09:00:00', '2026-12-08 18:00:00', NULL, NULL, '图书馆一楼大厅', 4, '物理实验预习', '预约时段与物主安排冲突，未通过', '2026-12-04 09:30:00', '2026-12-04 10:10:00'),
(35, 17, 3, 5, '2026-12-27 09:00:00', '2027-01-02 18:00:00', NULL, NULL, '学生活动中心', 0, '周末短途出行', NULL, '2026-12-23 09:20:00', '2026-12-23 09:20:00'),
(36, 16, 5, 32, '2026-12-05 09:00:00', '2026-12-07 18:00:00', '2026-12-07 16:50:00', '725310', '学生活动中心', 2, '社团宣讲试用', NULL, '2026-12-04 20:00:00', '2026-12-07 16:50:00');

INSERT INTO `handover_staff` (`id`, `name`, `station`, `status`, `create_time`, `update_time`) VALUES
(1, '张伟', '图书馆一楼服务台', 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(2, '刘洋', '体育馆器材室', 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(3, '陈静', '学生活动中心服务站', 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00'),
(4, '王磊', '宿舍区快递点服务站', 1, '2026-06-01 09:00:00', '2026-06-01 09:00:00');

INSERT INTO `handover_record` (`id`, `borrow_id`, `staff_id`, `staff_name`, `station`, `item_title`, `action`, `condition_note`, `create_time`) VALUES
(1, 28, 4, '王磊', '宿舍区快递点服务站', '罗技 M720 无线鼠标', 'LEND', '鼠标、优联接收器与说明书齐全，外观完好', '2026-12-20 09:05:00'),
(2, 29, 1, '张伟', '图书馆一楼服务台', '大学物理实验讲义（含报告模板）', 'LEND', '书页平整无缺页，批注处已说明', '2026-12-10 09:05:00'),
(3, 29, 1, '张伟', '图书馆一楼服务台', '大学物理实验讲义（含报告模板）', 'RETURN', '归还完好，无新增涂写', '2026-12-15 16:40:00'),
(4, 30, 2, '刘洋', '体育馆器材室', '迪卡侬训练跳绳', 'LEND', '跳绳与收纳袋齐全', '2026-12-01 09:05:00'),
(5, 30, 2, '刘洋', '体育馆器材室', '迪卡侬训练跳绳', 'RETURN', '收纳袋拉链头损坏，已登记异常', '2026-12-08 17:20:00'),
(6, 31, 4, '王磊', '宿舍区快递点服务站', '小米台灯 Pro', 'LEND', '台灯与电源线齐全，已通电测试', '2026-12-15 09:05:00'),
(7, 36, 3, '陈静', '学生活动中心服务站', '小蜜蜂便携扩音器', 'LEND', '扩音器、麦克风线与挂带齐全', '2026-12-05 09:05:00'),
(8, 36, 3, '陈静', '学生活动中心服务站', '小蜜蜂便携扩音器', 'RETURN', '外观完好，电池仓干净', '2026-12-07 16:50:00');

INSERT INTO `abnormal_record` (`id`, `borrow_id`, `item_id`, `user_id`, `responsible_user_id`, `type`, `description`, `images`, `handle_status`, `handle_remark`, `create_time`, `update_time`) VALUES
(4, 30, 12, 2, 4, 1, '归还时发现收纳袋拉链头损坏，无法完全拉合。', NULL, 1, '借用人补偿 10 元，双方已确认。', '2026-12-08 17:30:00', '2026-12-09 09:10:00'),
(5, 31, 13, 2, NULL, 4, '台灯电源线接口接触不良，偶尔闪烁。', NULL, 0, NULL, '2026-12-22 20:20:00', '2026-12-22 20:20:00');

INSERT INTO `borrow_review` (`id`, `borrow_id`, `reviewer_id`, `target_user_id`, `rating`, `content`, `create_time`) VALUES
(11, 29, 5, 3, 5, '讲义很详细，报告模板特别实用，复习帮了大忙！', '2026-12-15 18:10:00'),
(12, 29, 3, 5, 5, '借用人爱惜书本，按时归还，沟通很顺畅。', '2026-12-15 19:20:00'),
(13, 30, 4, 2, 5, '跳绳手感很好，收纳袋也方便携带。', '2026-12-08 18:00:00'),
(14, 30, 2, 4, 4, '按时归还，整体保养得不错。', '2026-12-08 18:30:00'),
(15, 36, 32, 5, 5, '扩音器声音清晰，续航也不错，招新帮了大忙！', '2026-12-07 17:30:00'),
(16, 36, 5, 32, 5, '新同学很守时，用完及时归还。', '2026-12-07 18:10:00');

INSERT INTO `admin_operation_log` (`id`, `admin_id`, `admin_name`, `action`, `target_type`, `target_id`, `detail`, `create_time`) VALUES
(39, 1, 'admin', '审核通过', 'ITEM', 11, '《大学物理实验讲义（含报告模板）》', '2026-12-08 10:00:00'),
(40, 1, 'admin', '审核通过', 'ITEM', 12, '《迪卡侬训练跳绳》', '2026-11-28 09:30:00'),
(41, 1, 'admin', '审核通过', 'ITEM', 13, '《小米台灯 Pro》', '2026-12-12 18:20:00'),
(42, 1, 'admin', '确认借出', 'BORROW', 30, '《迪卡侬训练跳绳》', '2026-12-01 09:05:00'),
(43, 1, 'admin', '确认归还', 'BORROW', 30, '《迪卡侬训练跳绳》', '2026-12-08 17:20:00'),
(44, 1, 'admin', '处理异常', 'ABNORMAL', 4, '损坏：借用人补偿 10 元，双方已确认。', '2026-12-09 09:10:00'),
(45, 1, 'admin', '审核驳回', 'ITEM', 20, '《羽毛球手胶与护腕套装》', '2026-12-13 11:15:00'),
(46, 1, 'admin', '审核通过', 'ITEM', 17, '《通勤双肩包》', '2026-12-15 10:40:00'),
(47, 1, 'admin', '确认借出', 'BORROW', 36, '《小蜜蜂便携扩音器》', '2026-12-05 09:05:00'),
(48, 1, 'admin', '确认归还', 'BORROW', 36, '《小蜜蜂便携扩音器》', '2026-12-07 16:50:00'),
(49, 1, 'admin', '确认借出', 'BORROW', 29, '《大学物理实验讲义（含报告模板）》', '2026-12-10 09:05:00'),
(50, 1, 'admin', '确认归还', 'BORROW', 29, '《大学物理实验讲义（含报告模板）》', '2026-12-15 16:40:00'),
(51, 1, 'admin', '下架物品', 'ITEM', 19, '《机械键盘（青轴 87 键）》', '2026-12-10 16:00:00'),
(52, 1, 'admin', '确认借出', 'BORROW', 31, '《小米台灯 Pro》', '2026-12-15 09:05:00'),
(53, 1, 'admin', '新增分类', 'CATEGORY', 7, '服饰配件', '2026-12-01 09:00:00'),
(54, 1, 'admin', '新增分类', 'CATEGORY', 8, '文具办公', '2026-12-01 09:00:00');

INSERT INTO `item_favorite` (`id`, `user_id`, `item_id`, `create_time`) VALUES
(18, 2, 15, '2026-12-19 21:10:00'),
(19, 5, 11, '2026-12-09 09:00:00'),
(20, 3, 12, '2026-11-29 20:30:00'),
(21, 4, 11, '2026-12-10 14:00:00'),
(22, 2, 13, '2026-12-14 22:00:00'),
(23, 4, 16, '2026-12-16 10:30:00'),
(24, 5, 17, '2026-12-16 19:00:00'),
(25, 3, 13, '2026-12-18 20:00:00'),
(26, 4, 17, '2026-12-18 08:30:00'),
(27, 5, 18, '2026-12-20 19:10:00'),
(28, 32, 16, '2026-12-06 09:30:00'),
(29, 33, 15, '2026-12-21 09:00:00');

INSERT INTO `item_comment` (`id`, `item_id`, `parent_id`, `user_id`, `reply_to_user_id`, `content`, `create_time`) VALUES
(6, 15, 0, 3, NULL, '这款鼠标可以同时连三台设备吗？想在平板和电脑之间切换。', '2026-12-20 12:10:00'),
(7, 15, 6, 4, 3, '可以的，支持蓝牙双设备和优联接收器三设备切换，切换键在滚轮后面。', '2026-12-20 13:05:00'),
(8, 15, 6, 3, 4, '太好了，等归还回来就预约～', '2026-12-20 13:20:00'),
(9, 13, 0, 3, NULL, '台灯有三档色温吗？宿舍晚上看书想用暖光。', '2026-12-14 08:30:00'),
(10, 13, 9, 4, 3, '有的，暖光、自然光、冷光三档，亮度还能无级调节。', '2026-12-14 10:00:00'),
(11, 11, 0, 4, NULL, '讲义里的实验报告模板是纸质版还是电子版？', '2026-12-09 16:40:00'),
(12, 11, 11, 3, 4, '纸质模板附在书后，也可以拍照存档。', '2026-12-09 18:15:00'),
(13, 16, 0, 2, NULL, '扩音器续航大概多久？社团招新想用一整天。', '2026-12-17 10:20:00'),
(14, 16, 13, 5, 2, '满电可以连续用 6-8 小时，招新一天足够用。', '2026-12-17 12:00:00'),
(15, 12, 0, 5, NULL, '跳绳长度可以调节吗？', '2026-12-02 19:30:00'),
(16, 12, 15, 2, 5, '可以调节，剪短后建议保留多余绳长备用。', '2026-12-03 09:10:00'),
(17, 18, 0, 3, NULL, '这本辅导讲义和高数同济第七版配套吗？', '2026-12-22 20:40:00');

INSERT INTO `user_notification` (`id`, `user_id`, `type`, `title`, `content`, `related_type`, `related_id`, `read_status`, `create_time`, `update_time`) VALUES
(89, 4, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《罗技 M720 无线鼠标》，时段 12-20 09:00 至 12-27 18:00，请及时处理。', 'BORROW', 28, 1, '2026-12-19 20:10:00', '2026-12-19 20:15:00'),
(90, 3, 'BORROW_LENT', '物品已借出', '物主已确认《罗技 M720 无线鼠标》借出，交接码 482915，请按约定时间归还。', 'BORROW', 28, 0, '2026-12-20 09:05:00', '2026-12-20 09:05:00'),
(91, 4, 'RETURN_REQUESTED', '归还待确认', '对方已确认归还《小米台灯 Pro》，等待管理员最终确认。', 'BORROW', 31, 0, '2026-12-22 20:15:00', '2026-12-22 20:15:00'),
(92, 2, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《线性代数辅导讲义》，时段 12-26 09:00 至 12-30 18:00，请及时处理。', 'BORROW', 32, 1, '2026-12-22 15:30:00', '2026-12-22 16:00:00'),
(93, 3, 'RESERVATION_CREATED', '收到新的借用预约', '有同学预约了《通勤双肩包》，时段 12-27 09:00 至 01-02 18:00，请及时处理。', 'BORROW', 35, 0, '2026-12-23 09:20:00', '2026-12-23 09:20:00'),
(94, 3, 'BORROW_RETURNED', '归还已确认', '《大学物理实验讲义（含报告模板）》已由管理员确认归还，物品恢复可借。', 'BORROW', 29, 1, '2026-12-15 16:40:00', '2026-12-15 17:00:00'),
(95, 5, 'BORROW_RETURNED', '物品已归还', '《大学物理实验讲义（含报告模板）》已完成归还，感谢你的使用。', 'BORROW', 29, 1, '2026-12-15 16:40:00', '2026-12-15 17:00:00'),
(96, 32, 'BORROW_LENT', '物品已借出', '物主已确认《小蜜蜂便携扩音器》借出，交接码 725310，请按约定时间归还。', 'BORROW', 36, 1, '2026-12-05 09:05:00', '2026-12-05 09:10:00'),
(97, 32, 'BORROW_RETURNED', '物品已归还', '《小蜜蜂便携扩音器》已完成归还，感谢你的使用。', 'BORROW', 36, 0, '2026-12-07 16:50:00', '2026-12-07 16:50:00'),
(98, 2, 'ABNORMAL_HANDLED', '异常已处理', '你登记的异常已处理：借用人补偿 10 元，双方已确认。', 'ABNORMAL', 4, 0, '2026-12-09 09:10:00', '2026-12-09 09:10:00'),
(99, 5, 'SYSTEM', '收到新的借用评价', '你在一次借用中收到了新的评价，可前往个人信用档案查看。', 'BORROW', 36, 0, '2026-12-07 17:30:00', '2026-12-07 17:30:00'),
(100, 3, 'SYSTEM', '收到新的借用评价', '你在一次借用中收到了新的评价，可前往个人信用档案查看。', 'BORROW', 29, 1, '2026-12-15 18:10:00', '2026-12-15 18:10:00'),
(101, 5, 'ITEM_AUDIT', '物品审核未通过', '你发布的《羽毛球手胶与护腕套装》未通过审核：描述与图片不一致，请补充实拍图后重新提交', 'ITEM', 20, 1, '2026-12-13 11:15:00', '2026-12-13 11:20:00'),
(102, 4, 'ITEM_AUDIT', '物品审核通过', '你发布的《小米台灯 Pro》已通过审核，现已上架。', 'ITEM', 13, 1, '2026-12-12 18:20:00', '2026-12-12 18:30:00'),
(103, 4, 'SYSTEM', '物品已被管理员下架', '《机械键盘（青轴 87 键）》已被管理员下架，如有疑问请联系管理员。', 'ITEM', 19, 0, '2026-12-10 16:00:00', '2026-12-10 16:00:00');

SET FOREIGN_KEY_CHECKS = 1;

-- 校验：12 张业务表，share_item / borrow_record / abnormal_record / borrow_review / item_favorite / item_comment / user_notification 等共 19 个外键关联
