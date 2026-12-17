-- 实验室可玩化：交互运行方式与沙箱配置。
ALTER TABLE `blog_lab`
    ADD COLUMN `runtime` VARCHAR(20) NOT NULL DEFAULT 'EXTERNAL' COMMENT '运行方式：EXTERNAL / HTML / WASM' AFTER `demo_url`,
    ADD COLUMN `demo_config` LONGTEXT DEFAULT NULL COMMENT '可玩化配置 JSON：代码、依赖、参数、超时等' AFTER `runtime`;
