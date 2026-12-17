# NOFRAME 后端开发指南

## 1. 运行

```bash
# 依赖：MySQL 8、Redis 7
cd noframe-server
cp .env.example .env   # 填写本地数据库等配置
mvn -q -DskipTests package
java -jar noframe-bootstrap/target/noframe-server-1.0.0.jar

# 多模块结构：noframe-common / noframe-media / noframe-core / noframe-content /
# noframe-community / noframe-agent / noframe-system / noframe-bootstrap（启动与资源）
```

配置注入方式（优先级从高到低）：

1. 系统环境变量 / Docker Compose 注入
2. `noframe-server/.env`
3. `application.yml` 中的非敏感默认值

`.env` 通过 `spring.config.import` 加载，兼容以下启动目录：

- `noframe-server/.env`（推荐，`cd noframe-server` 启动）
- 仓库根目录下的 `noframe-server/.env`（IDE / `mvn -f` 从根目录启动）
- 上级目录 `.env`

`.env` 已被 `.gitignore` 与 `.dockerignore` 排除，**禁止提交真实密码、邮箱授权码、OSS Secret**。

常用变量：

- MySQL：`DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD`
- Redis：`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`
- 邮件：`MAIL_ENABLED`、`MAIL_HOST`、`MAIL_PORT`、`MAIL_USERNAME`、`MAIL_PASSWORD`、`MAIL_FROM`
- OSS：`OSS_ENABLED`、`OSS_ENDPOINT`、`OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET`、`OSS_BUCKET`、`OSS_PUBLIC_BASE_URL`

## 2. 包结构

```text
com.noframe
├── common        # Result / PageResult / 异常 / 分页 / 工具
├── config        # MyBatis-Plus、Sa-Token、Jackson、OpenAPI、属性
├── security      # StpInterfaceImpl（角色 / 权限）
├── auth          # 认证、验证码、登录日志
├── user          # 用户、角色、用户管理
├── article       # 文章
├── category      # 分类
├── tag           # 标签
├── project       # 作品
├── laboratory    # 实验室
├── note          # 笔记
├── comment       # 评论
├── interaction   # 点赞 / 收藏
├── banner        # Banner（位于 site 包）
├── site          # 站点配置、SEO 端点
├── file          # 文件与存储
└── statistics    # 访问统计、仪表盘、操作日志
```

## 3. 分层规范

- Controller：`@Valid` 参数校验、`@SaCheckLogin` / `@SaCheckRole` 权限注解、调用 Service。
- Service：业务规则、事务、权限相关的二次校验（如角色提升限制）。
- Mapper：MyBatis-Plus `BaseMapper` 或注解 SQL。
- DTO / VO / Entity 分离；Entity 不直接返回给前端。
- 异常统一抛 `BusinessException`，不要手写 `if (...) return Result.fail(...)` 的业务分支。

## 4. 统一响应与异常

```java
return Result.ok(data);
throw new BusinessException("业务提示");
throw new BusinessException(ResultCode.FORBIDDEN, "没有权限");
```

`GlobalExceptionHandler` 将异常映射为对应 HTTP 状态码和统一 JSON。

## 5. 数据与时间

- 实体继承 `BaseEntity`（id、createTime、updateTime）。
- 自动填充由 `MyMetaObjectHandler` 完成；不要手写时间字段。
- 统计类自增（view/like/favorite/comment）使用 Mapper 原生 `UPDATE`，避免触发 `update_time` 变更。

## 6. 认证与权限

- 前台登录：邮箱密码 / 邮箱验证码。
- 管理端登录：`POST /api/v1/auth/admin/login`，使用 `sys_user.username + 密码`，且必须具有 ADMIN / SUPER_ADMIN 角色。
- 本地默认管理端账号：`admin / admin123`（生产环境必须修改）。
- 登录：`StpUtil.login(userId)`，返回 Token。
- 需要登录：`@SaCheckLogin`。
- 后台：`@SaCheckRole(value = {"ADMIN","SUPER_ADMIN"}, mode = SaMode.OR)`。
- 超级管理员专属：`StpUtil.hasRole("SUPER_ADMIN")`。
- 禁止仅靠前端隐藏；所有后台接口必须在后端校验。

## 7. 邮箱验证码与邮件配置

- 管理后台「站点配置 → 邮件配置」填写 SMTP 主机、端口、账号、授权码、发件人，保存后可点击「保存并发送测试邮件」验证。
- 465 端口使用 SSL；587 端口请关闭 SSL 使用 STARTTLS。
- SMTP 密码 / 授权码不会回显，显示 `********` 时保持原值即可。
- 环境变量 `MAIL_*` 可作为未填写字段的回退值。
- 接口：`POST /api/v1/auth/email/send-code`，场景 `REGISTER / LOGIN / RESET / CHANGE / USERNAME`。
- 邮件模板位于 `auth/util/EmailTemplateRenderer.java`：品牌化 HTML + 纯文本兜底；新增场景时同步补充 `sceneContent`、`EmailCodeService` 与 `SendCodeRequest`。
- 两步验证找回使用独立接口与 `TWO_FACTOR` 场景，不经过通用 `send-code`。
- 测试接口：`POST /api/v1/admin/mail/test`，使用同一套 HTML 模板。
- Redis 键：`noframe:email:code:{scene}:{email}`，默认 10 分钟。
- 频率：60 秒间隔、每日 10 次、错误 5 次失效。
- 数据库 `sys_email_code` 只保存 SHA-256 哈希；业务日志禁止输出验证码。
- 邮件未启用（`MAIL_ENABLED=false`）时仅跳过实际发送，开发环境可从 Redis 获取验证码调试。

## 8. 文件上传

- `POST /api/v1/admin/files/upload-policy` 生成 OSS PostObject 凭证或本地上传凭证。
- `POST /api/v1/admin/files/local-upload` 本地模式上传。
- `POST /api/v1/admin/files/complete` 校验对象存在并写入 `sys_file`。
- 删除前执行引用检查。

## 9. 测试

```bash
mvn test
```

现有测试覆盖邮箱验证码发送、校验与错误次数限制。新增关键业务（认证、权限、互动、文件引用检查）应补充单元测试。

## 10. 新增模块步骤

1. 在 `database/schema.sql` 建表（含统一时间字段）。
2. 新建 `entity / mapper / dto / vo / service / controller`。
3. 所有查询参数加校验，写接口加权限注解。
4. 更新 `docs/api-design.md`。
5. 补充测试并执行 `mvn test`。
