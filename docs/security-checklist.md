# NOFRAME 生产环境安全检查清单

## 账号与权限

- [ ] 修改默认管理员密码（`admin123`）
- [ ] 禁用或删除演示账号 `demo@noframe.local`
- [ ] 确认管理员用户名 `admin` 已修改为不可猜测的值
- [ ] 管理员与超级管理员账号使用强密码，不与个人其他账号复用
- [ ] 确认普通用户无法访问 `/api/v1/admin/**`（后端 403）
- [ ] 确认只有 SUPER_ADMIN 能调整角色
- [ ] 检查后台用户状态（禁用后立即失效）
- [ ] 管理员已启用 TOTP 两步验证，恢复码已离线保存
- [ ] 已确认恢复码剩余数量，快用完时重新生成；绑定邮箱可正常接收找回验证码
- [ ] 服务器管理员知道 `deploy/backup/reset-2fa.sh` 的使用方式（身份验证器与恢复码都丢失时）
- [ ] 定期审计登录日志与操作日志

## 密钥与配置

- [ ] `.env` 不入库、不提交 Git，权限设为 `600`
- [ ] MySQL、Redis 使用强密码
- [ ] MySQL / Redis 端口不暴露公网（compose 已默认不映射）
- [ ] OSS AccessKey Secret 仅存在于后端环境变量或数据库存储配置中
- [ ] 管理后台读取存储 / 邮件配置时 Secret 与 SMTP 授权码已掩码（`********`），不会回显
- [ ] SMTP 密码使用独立授权码，不与其他账号密码相同
- [ ] 数据库账号权限最小化，避免无关人员读取 `sys_site_config`
- [ ] 前端构建产物中不包含任何 Secret
- [ ] Spring Boot 生产 profile 关闭 Swagger 与异常堆栈
- [ ] 生产日志不输出验证码、密码、Token、AccessKey

## 网络与传输

- [ ] 全站 HTTPS（博客与管理后台）
- [ ] HTTP 301 跳转 HTTPS
- [ ] HSTS、X-Content-Type-Options、X-Frame-Options、Referrer-Policy 已启用
- [ ] Content-Security-Policy 与 Permissions-Policy 已启用，浏览器控制台无 CSP 拦截报错
- [ ] 管理后台使用独立域名；如需更高安全等级，可在 Nginx 增加 IP 白名单
- [ ] 防火墙仅开放 22 / 80 / 443
- [ ] 证书自动续期任务已配置并验证

管理后台 IP 白名单示例（边缘 Nginx）：

```nginx
location / {
    allow 203.0.113.10;
    deny all;
    proxy_pass http://noframe_admin;
}
```

## 应用安全

- [ ] 所有接口参数使用 Spring Validation
- [ ] 密码 BCrypt 哈希存储
- [ ] 邮箱验证码限制：60 秒间隔、每日上限、错误次数、一次性使用
- [ ] 验证码不写入业务日志
- [ ] Markdown 渲染经 DOMPurify 净化
- [ ] SQL 全部使用 MyBatis 参数绑定
- [ ] 文件上传限制类型与大小（20MB），UUID 命名
- [ ] 删除文件前执行引用检查
- [ ] CORS 仅允许站点域名（同域部署时无需放宽）
- [ ] 登录、注册、验证码、评论与上传接口已启用 Redis 限流
- [ ] TOTP 登录挑战 5 分钟过期、最多尝试 5 次，恢复码一次性使用
- [ ] 后台写操作记录操作日志

## 数据与备份

- [ ] 已配置每日数据库备份
- [ ] 已验证一次恢复流程
- [ ] 已开启定期还原演练（`BACKUP_VERIFY_ENABLED=true`），最近一次演练通过
- [ ] 还原演练使用具备 `CREATE / DROP DATABASE` 权限的专用账号
- [ ] 备份文件存放在与应用不同的磁盘 / 对象存储
- [ ] 后台「数据备份」仅管理员可访问，备份目录不在 Web 静态目录内
- [ ] 面板恢复前自动生成快照，备份下载仅限可信设备
- [ ] 保留至少 7 天备份
- [ ] 定期清理过期日志与无用文件

## 依赖与运维

- [ ] 定期升级 Spring Boot / 前端依赖并修补安全漏洞（Dependabot 已开启）
- [ ] CI 密钥扫描（gitleaks）与依赖变更审查已通过
- [ ] Docker 基础镜像定期更新
- [ ] 监控磁盘、内存、CPU、数据库连接数（Prometheus + Grafana 已接入）
- [ ] 告警已转发到飞书 / 钉钉并完成一次触发验证
- [ ] 配置日志轮转（logrotate 或 Docker 日志驱动）
- [ ] 站点维护模式与维护提示已验证
- [ ] 备案信息（如适用）已配置并正确展示
