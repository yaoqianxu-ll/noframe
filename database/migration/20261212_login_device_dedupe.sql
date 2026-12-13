-- ------------------------------------------------------------
-- 登录设备去重
-- 背景：同一物理设备（user_id + device_type + os_name + browser_name）
--       此前每次登录都会插入新行，导致设备列表不断膨胀。
-- 本次迁移：
--   1. 清理历史重复数据，仅保留每个物理设备最新的一行
--      （按 login_time、id 倒序判定“最新”）；
--   2. 为物理设备标识列补充普通索引，加速后续按设备查找更新。
-- 说明：索引为非唯一索引，应用层负责在登录时原地更新已有行。
-- ------------------------------------------------------------

-- 1. 删除历史重复设备记录：同一设备只保留 login_time 最新（相同时 id 最大）的一行
--    浏览器按“家族”归并（去掉版本号），避免 Chrome/Edge 升级版本后产生新设备行。
SET NAMES utf8mb4;

DELETE d
FROM `sys_login_device` d
JOIN `sys_login_device` keep
  ON keep.`user_id` = d.`user_id`
 AND keep.`device_type` = d.`device_type`
 AND keep.`os_name` = d.`os_name`
 AND SUBSTRING_INDEX(keep.`browser_name`, ' ', 1) = SUBSTRING_INDEX(d.`browser_name`, ' ', 1)
 AND (keep.`login_time` > d.`login_time`
      OR (keep.`login_time` = d.`login_time` AND keep.`id` > d.`id`));

-- 2. 物理设备标识索引（可重复执行）
-- 目标语句：
--   CREATE INDEX idx_sys_login_device_identity
--       ON sys_login_device (user_id, device_type, os_name, browser_name);
-- 为便于重复执行，先查询 information_schema，仅在索引不存在时创建。
SET @idx_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_login_device'
      AND index_name = 'idx_sys_login_device_identity'
);
SET @idx_sql := IF(
    @idx_exists = 0,
    'CREATE INDEX idx_sys_login_device_identity ON sys_login_device (user_id, device_type, os_name, browser_name)',
    'SELECT ''idx_sys_login_device_identity already exists, skipped'' AS msg'
);
PREPARE idx_stmt FROM @idx_sql;
EXECUTE idx_stmt;
DEALLOCATE PREPARE idx_stmt;
