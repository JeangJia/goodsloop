-- 在已有 goodsloop 数据库中执行，可重复运行。
-- 为异常记录表增加交接员ID列，用于交接员绩效统计。
USE `goodsloop`;

-- MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，先判断列是否存在再执行
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'goodsloop' AND TABLE_NAME = 'abnormal_record' AND COLUMN_NAME = 'staff_id'
);

SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `abnormal_record` ADD COLUMN `staff_id` BIGINT DEFAULT NULL COMMENT ''交接员ID，交接工作台登记异常时记录'' AFTER `responsible_user_id`, ADD KEY `idx_abnormal_staff` (`staff_id`)',
    'SELECT ''column staff_id already exists''');

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
