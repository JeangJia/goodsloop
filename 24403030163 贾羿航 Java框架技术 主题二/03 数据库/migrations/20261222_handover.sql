-- 在已有 goodsloop 数据库中执行，可重复运行。
USE `goodsloop`;

CREATE TABLE IF NOT EXISTS `handover_staff` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL COMMENT '交接员姓名',
    `station`     VARCHAR(100) NOT NULL COMMENT '校园服务站',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1-启用，0-停用',
    `create_time` DATETIME     NOT NULL,
    `update_time` DATETIME     NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '交接员档案';

CREATE TABLE IF NOT EXISTS `handover_record` (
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
