-- 标记用户是否已设置可用的登录密码；第三方登录自动创建的账号默认为未设置。
ALTER TABLE `sys_user`
    ADD COLUMN `password_set` TINYINT NOT NULL DEFAULT 1 COMMENT '是否已设置可用登录密码：1 是 0 否（第三方登录自动创建）' AFTER `password`;

UPDATE `sys_user` u
SET u.`password_set` = 0
WHERE u.`password_set` = 1
  AND EXISTS (SELECT 1 FROM `sys_user_oauth` o WHERE o.`user_id` = u.`id`)
  AND (u.`username` LIKE 'gh\\_%' OR u.`username` LIKE 'ge\\_%' OR u.`username` LIKE 'gg\\_%');
