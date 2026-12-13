-- 管理端用户名登录
SET NAMES utf8mb4;

ALTER TABLE sys_user
    ADD COLUMN username VARCHAR(64) DEFAULT NULL COMMENT '登录用户名（管理端）' AFTER id,
    ADD UNIQUE KEY uk_sys_user_username (username);

-- 本地默认管理员：admin / admin123
UPDATE sys_user
SET username = 'admin',
    password = '$2a$10$VuUqF01Awl3Krzd2RxeDrO6JmU6XicJQHDkLVKZxDgPG6W5C/00QG'
WHERE id = 1 AND email = 'admin@noframe.local';
