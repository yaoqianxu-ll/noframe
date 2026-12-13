-- 登录用户名：注册必填，支持用户名 + 密码登录
-- username 列与唯一索引已存在，这里仅为演示账号补充默认用户名。

SET NAMES utf8mb4;

UPDATE `sys_user`
SET `username` = 'demo'
WHERE `email` = 'demo@noframe.local'
  AND (`username` IS NULL OR `username` = '');
