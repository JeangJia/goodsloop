-- 为已有 goodsloop 数据库增加交接员登录账号（可重复运行，初始密码 123456）
USE `goodsloop`;

INSERT INTO `sys_user` (`username`, `password`, `real_name`, `nickname`, `email`, `role`, `status`, `create_time`, `update_time`)
SELECT 'handover', 'e10adc3949ba59abbe56e057f20f883e', '交接员', '交接员', 'handover@campus.edu', 'HANDOVER', 1, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_user` WHERE `username` = 'handover');
