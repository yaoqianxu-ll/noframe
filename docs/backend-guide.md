# NOFRAME 后端开发指南

## 1. 运行

```bash
# 依赖：MySQL 8、Redis 7
cd noframe-server
mvn spring-boot:run
```

默认连接：

- MySQL：`localhost:3306/noframe`，用户 `noframe` / `noframe123`
- Redis：`localhost:6379`
- 可通过环境变量覆盖：`DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`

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

- 登录：`StpUtil.login(userId)`，返回 Token。
- 需要登录：`@SaCheckLogin`。
- 后台：`@SaCheckRole(value = {"ADMIN","SUPER_ADMIN"}, mode = SaMode.OR)`。
- 超级管理员专属：`StpUtil.hasRole("SUPER_ADMIN")`。
- 禁止仅靠前端隐藏；所有后台接口必须在后端校验。

## 7. 邮箱验证码

- 接口：`POST /api/v1/auth/email/send-code`，场景 `REGISTER / LOGIN / RESET`。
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
