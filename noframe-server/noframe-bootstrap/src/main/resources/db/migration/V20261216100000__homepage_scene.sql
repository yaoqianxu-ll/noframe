-- 第三阶段 P0：3D 首页文案、场景元素与降级开关（公开配置，前台读取后生效）。

INSERT IGNORE INTO `sys_site_config`
    (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
VALUES
    ('homepage', 'homepage_scene_enabled', 'true', 'boolean', '启用 3D 内容星图（低性能设备、WebGL 不可用或开启减少动态效果时自动降级为静态内容星图）', 1),
    ('homepage', 'homepage_scene_max_objects', '6', 'number', '3D 场景最多呈现的内容物件数量（3-12）', 2),
    ('homepage', 'homepage_scene_particles', '420', 'number', '3D 场景粒子数量（80-900，数量越高越耗性能）', 3),
    ('homepage', 'homepage_scene_hint', '移动视角 · 点击物件进入', 'text', '3D 场景右下角操作提示', 4),
    ('homepage', 'homepage_eyebrow', 'NOFRAME / PERSONAL DIGITAL LAB', 'text', '首屏标题上方的英文引导语', 5),
    ('homepage', 'homepage_title', '打破', 'text', '首屏主标题第一行', 6),
    ('homepage', 'homepage_title_accent', '框架', 'text', '首屏主标题描边行', 7),
    ('homepage', 'homepage_description', '在代码、设计与实验之间，构建一个不设边界的数字世界。', 'textarea', '首屏个人介绍', 8),
    ('homepage', 'homepage_focus_words', '写代码,做设计,跑实验,记笔记', 'text', '首屏动态词条，使用逗号分隔（最多 6 项）', 9),
    ('homepage', 'homepage_primary_label', '进入 Journal', 'text', '首屏主按钮文案', 10),
    ('homepage', 'homepage_primary_link', '/journal', 'text', '首屏主按钮链接（站内路径或 http(s) 地址）', 11),
    ('homepage', 'homepage_secondary_label', '浏览作品', 'text', '首屏次按钮文案', 12),
    ('homepage', 'homepage_secondary_link', '/works', 'text', '首屏次按钮链接（站内路径或 http(s) 地址）', 13),
    ('homepage', 'homepage_journal_title', '最新写作', 'text', '最新写作区块标题', 14),
    ('homepage', 'homepage_journal_description', '构建过程、工程实践与日常思考的长期记录。', 'textarea', '最新写作区块说明', 15),
    ('homepage', 'homepage_works_title', '精选作品', 'text', '精选作品区块标题', 16),
    ('homepage', 'homepage_works_description', '从想法到上线，会被长期维护的产品与实验。', 'textarea', '精选作品区块说明', 17),
    ('homepage', 'homepage_labs_title', '实验室', 'text', '实验室区块标题', 18),
    ('homepage', 'homepage_labs_description', '在浏览器里跑的交互实验，欢迎上手玩一玩。', 'textarea', '实验室区块说明', 19),
    ('homepage', 'homepage_notes_title', '最近笔记', 'text', '最近笔记区块标题', 20),
    ('homepage', 'homepage_notes_description', '短小的学习切片，记下刚弄明白的事。', 'textarea', '最近笔记区块说明', 21),
    ('homepage', 'homepage_cta_eyebrow', 'OPEN FOR COLLABORATION', 'text', '首页底部合作区块引导语', 22),
    ('homepage', 'homepage_cta_title', '有一个想法？', 'text', '首页底部合作区块标题', 23),
    ('homepage', 'homepage_cta_accent', '一起把它做出来。', 'text', '首页底部合作区块强调文案', 24),
    ('homepage', 'homepage_cta_description', '产品、交互实验或一篇长文，都欢迎来信聊聊。', 'textarea', '首页底部合作区块说明', 25);
