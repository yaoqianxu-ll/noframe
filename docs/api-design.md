# NOFRAME API 设计

## 1. 基本约定

- 统一前缀：`/api/v1`；后台接口：`/api/v1/admin/**`。
- 统一响应：
  ```json
  { "code": 200, "message": "操作成功", "data": null }
  ```
- 分页结构：
  ```json
  { "records": [], "total": 0, "page": 1, "pageSize": 10, "pages": 0 }
  ```
- 认证：`Authorization: Bearer <token>`（Sa-Token）。
- 时间格式：`yyyy-MM-dd HH:mm:ss`。
- 错误码：`400` 参数错误、`401` 未登录、`403` 无权限、`404` 不存在、`409` 冲突、`429` 请求频繁、`500` 服务异常。
- Swagger：开发环境 `http://localhost:8080/swagger-ui.html`（生产环境通过 `application-prod.yml` 关闭）。

## 2. 认证

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/email/send-code` | 公开 | 发送验证码，`scene=REGISTER\|LOGIN\|RESET\|CHANGE\|USERNAME` |
| POST | `/api/v1/auth/register` | 公开 | 邮箱 + 用户名注册并自动登录 |
| POST | `/api/v1/auth/admin/login` | 公开 | 管理端用户名密码登录 |
| POST | `/api/v1/auth/login/password` | 公开 | 邮箱或用户名密码登录（`account`） |
| POST | `/api/v1/auth/login/code` | 公开 | 邮箱验证码登录 |
| POST | `/api/v1/auth/password/reset` | 公开 | 验证码重置密码 |
| POST | `/api/v1/auth/password/change` | 登录 | 修改密码 |
| POST | `/api/v1/auth/logout` | 登录 | 退出当前登录 |
| POST | `/api/v1/auth/logout-all` | 登录 | 退出所有设备 |
| GET | `/api/v1/auth/me` | 登录 | 当前用户信息 |
| PUT | `/api/v1/auth/profile` | 登录 | 修改昵称 / 简介 |
| POST | `/api/v1/auth/username/change` | 登录 | 邮箱验证码修改登录用户名 |
| POST | `/api/v1/auth/email/change` | 登录 | 验证码修改绑定邮箱 |
| GET | `/api/v1/auth/devices` | 登录 | 我的登录设备（含在线状态、剩余有效期、当前设备标记） |
| GET | `/api/v1/auth/login-logs` | 登录 | 我的登录日志（含设备与系统信息） |
| POST | `/api/v1/users/me/avatar/upload-policy` | 登录 | 申请头像上传凭证（自动选择 OSS / 本地） |
| POST | `/api/v1/users/me/avatar/local-upload` | 登录 | 本地存储模式上传头像 |
| POST | `/api/v1/users/me/avatar/complete` | 登录 | 上传完成并提交审核，审核通过前不替换当前头像 |

发送验证码限制：60 秒间隔、单邮箱每日 10 次、错误 5 次失效、10 分钟有效期、使用后立即失效。

## 3. 站点与 SEO

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/v1/site/config` | 公开 | 分组站点配置（basic/copyright/filing/seo/other） |
| GET | `/api/v1/site/footer` | 公开 | Footer 动态信息（版权、备案、社交链接） |
| GET | `/api/v1/site/nav-menus` | 公开 | 启用中的前台导航菜单（含图标与排序） |
| GET | `/api/v1/site/banners?position=home` | 公开 | 时间窗口内启用的 Banner |
| POST | `/api/v1/site/banners/{id}/click` | 公开 | Banner 点击统计 |
| POST | `/api/v1/site/visit` | 公开 | 访问上报（60 秒去重） |
| GET | `/robots.txt` | 公开 | 动态 robots.txt |
| GET | `/sitemap.xml` | 公开 | 动态 Sitemap |

## 4. 内容（前台）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/articles` | 已发布文章分页；`categoryId/tagId/keyword/recommend` |
| GET | `/api/v1/articles/search?keyword=` | 关键词搜索 |
| GET | `/api/v1/articles/slug/{slug}` | 文章详情（阅读量 +1） |
| GET | `/api/v1/articles/{id}` | 文章详情 |
| GET | `/api/v1/categories?type=ARTICLE` | 启用分类 |
| GET | `/api/v1/tags` | 标签列表 |
| GET | `/api/v1/projects` | 作品分页；`featured` 可选 |
| GET | `/api/v1/projects/featured` | 精选作品 |
| GET | `/api/v1/projects/slug/{slug}` | 作品详情 |
| GET | `/api/v1/labs` | 实验室分页 |
| GET | `/api/v1/labs/slug/{slug}` | 实验室详情 |
| GET | `/api/v1/notes` | 笔记分页；`categoryId/keyword` |
| GET | `/api/v1/notes/slug/{slug}` | 笔记详情 |

## 5. 互动

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/v1/articles/{id}/comments` | 公开 | 已通过评论树 |
| POST | `/api/v1/comments` | 登录 | 发表评论 / 回复（进入待审核） |
| POST | `/api/v1/articles/{id}/like` | 登录 | 点赞（幂等） |
| DELETE | `/api/v1/articles/{id}/like` | 登录 | 取消点赞 |
| POST | `/api/v1/articles/{id}/favorite` | 登录 | 收藏（幂等） |
| DELETE | `/api/v1/articles/{id}/favorite` | 登录 | 取消收藏 |
| GET | `/api/v1/articles/{id}/interaction` | 可选 | 点赞 / 收藏状态与计数 |
| GET | `/api/v1/users/me/favorites` | 登录 | 我的收藏 |

## 6. 后台管理

> 以下接口均要求 `ADMIN` 或 `SUPER_ADMIN` 角色；写操作会记录操作日志。

### 用户与日志

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/users` | 用户分页（keyword/status） |
| GET | `/api/v1/admin/users/{id}` | 用户详情 |
| PATCH | `/api/v1/admin/users/{id}/status` | 启用 / 禁用 |
| PUT | `/api/v1/admin/users/{id}/role` | 调整角色（仅 SUPER_ADMIN） |
| GET | `/api/v1/admin/login-logs` | 登录日志 |
| GET | `/api/v1/admin/operation-logs` | 操作日志 |
| GET | `/api/v1/admin/avatar-reviews` | 待审核头像分页 |
| PATCH | `/api/v1/admin/avatar-reviews/{userId}/review` | 审核头像（1 通过 / 2 拒绝） |
| GET | `/api/v1/admin/statistics/overview` | 仪表盘聚合数据 |

### 内容

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET / POST | `/api/v1/admin/articles` | 分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/articles/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/articles/{id}/status` | 草稿 / 发布 / 下线 |
| GET / POST | `/api/v1/admin/categories` | 分类列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/categories/{id}` | 编辑 / 删除 |
| GET / POST | `/api/v1/admin/tags` | 标签列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/tags/{id}` | 编辑 / 删除 |
| GET / POST | `/api/v1/admin/projects` | 作品分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/projects/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/projects/{id}/status` | 发布状态 |
| GET / POST | `/api/v1/admin/labs` | 实验室分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/labs/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/labs/{id}/status` | 发布状态 |
| GET / POST | `/api/v1/admin/notes` | 笔记分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/notes/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/notes/{id}/status` | 发布状态 |

### 运营与系统

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET / POST | `/api/v1/admin/banners` | Banner 分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/banners/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/banners/{id}/status` | 启用 / 禁用 |
| PUT | `/api/v1/admin/banners/sort` | 拖拽排序（传 ids 顺序） |
| GET | `/api/v1/admin/comments` | 评论分页（status/keyword） |
| PATCH | `/api/v1/admin/comments/{id}/status` | 通过 / 拒绝 |
| DELETE | `/api/v1/admin/comments/{id}` | 删除（根评论连带回复） |
| POST | `/api/v1/admin/files/upload-policy` | 申请上传凭证 |
| POST | `/api/v1/admin/files/local-upload` | 本地模式上传（开发） |
| POST | `/api/v1/admin/files/complete` | 上传完成保存记录 |
| GET | `/api/v1/admin/files` | 文件分页 |
| DELETE | `/api/v1/admin/files/{id}` | 删除（引用检查） |
| GET / PUT | `/api/v1/admin/site/configs` | 读取 / 批量更新站点配置 |
| GET / POST | `/api/v1/admin/nav-menus` | 导航菜单列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/nav-menus/{id}` | 编辑 / 删除导航菜单 |
| PATCH | `/api/v1/admin/nav-menus/{id}/status` | 展示 / 隐藏导航菜单 |
| PUT | `/api/v1/admin/nav-menus/sort` | 按 ids 顺序重新排序 |
| POST | `/api/v1/admin/mail/test` | 发送测试邮件（需先保存 SMTP 配置） |

> 站点配置分组：`basic/copyright/filing/seo/security/mail/storage/other`。`security` 用于设置登录有效期（天）与无操作超时（分钟，0 表示不启用）；`mail`、`storage`、`security` 不会下发到前台公开配置。

## 7. 示例

登录：

```bash
curl -X POST http://localhost:8080/api/v1/auth/login/password \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@noframe.local","password":"Admin@123456"}'
```

携带 Token：

```bash
curl http://localhost:8080/api/v1/admin/users \
  -H 'Authorization: Bearer <token>'
```

完整接口参数与示例以 Swagger（开发环境）为准。
