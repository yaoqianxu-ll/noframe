# NOFRAME OSS 文件存储指南

## 1. 存储模型

- **OSS 默认启用**；凭证完整时使用 OSS 前端直传，凭证不完整或主动关闭时自动回退本地存储。
- Bucket 类型：**公共读、私有写**。
- 文件永久公开访问：数据库保存 Object Key 与固定 URL，不使用预签名读取 URL。
- 前端只接触上传凭证，不接触 AccessKey Secret。
- 目录结构：

```text
noframe/
├── logo/
├── avatar/
├── banner/
├── article/
├── project/
├── laboratory/
├── notes/
└── attachments/
```

上传文件使用 UUID 文件名，避免覆盖。对象 Key 形如：

```text
noframe/article/202612/7f3c2d...e91a.webp
```

## 2. 配置方式

### 方式一：管理后台（推荐）

「系统设置 → 站点配置 → 存储配置」填写：

| 配置项 | 说明 |
| --- | --- |
| `oss_enabled` | 是否启用 OSS，默认开启 |
| `oss_endpoint` | 例如 `oss-cn-hangzhou.aliyuncs.com` |
| `oss_bucket` | 公共读 Bucket 名称 |
| `oss_access_key_id` | AccessKey ID |
| `oss_access_key_secret` | AccessKey Secret，保存后不回显 |
| `oss_public_base_url` | 固定公开域名，可选 |

保存后立即生效，无需重启后端。凭证不完整时自动使用本地存储。

**Secret 安全**：管理端读取配置时 Secret 只返回 `********`；留空或提交掩码表示保持原值。Secret 仅存储在数据库与服务端内存中，不会出现在前台接口。

### 方式二：环境变量（`.env`）

```bash
OSS_ENABLED=true
OSS_ENDPOINT=oss-cn-hangzhou.aliyuncs.com
OSS_ACCESS_KEY_ID=...
OSS_ACCESS_KEY_SECRET=...
OSS_BUCKET=noframe-public
OSS_PUBLIC_BASE_URL=https://cdn.example.com   # 可选
```

优先级：管理后台字段 > 环境变量 > `application.yml` 默认值。
管理后台未填写的字段会回退到环境变量。

本地存储回退配置：

```bash
LOCAL_STORAGE_DIR=./uploads
LOCAL_STORAGE_BASE_URL=http://localhost:8080/uploads
```

## 3. 前端直传流程

```text
管理后台                  Spring Boot                阿里云 OSS
    │  申请上传凭证           │                          │
    │──────────────────────>│  校验管理员身份            │
    │<──────────────────────│  生成 PostObject 凭证      │
    │                                                       │
    │  直接 POST 文件 ─────────────────────────────────────>│
    │<───────────────────────────────────── 200 上传成功   │
    │                                                       │
    │  上报 ticket 完成 ──────>│  校验对象存在              │
    │                         │  写入 sys_file            │
    │<────────────────────────│  返回文件记录              │
```

凭证内容：`key`、`policy`、`OSSAccessKeyId`、`Signature`、`success_action_status=200`，默认 5 分钟有效。凭证与上传人绑定，一次性使用。

## 4. Bucket 配置要点

1. 读写权限：公共读 / 私有写。
2. CORS 配置（前台、管理后台与本地开发域名都必须加入，否则浏览器会拦截直传）：

```xml
<CORSConfiguration>
  <CORSRule>
    <AllowedOrigin>https://www.example.com</AllowedOrigin>
    <AllowedMethod>POST</AllowedMethod>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <ExposeHeader>ETag</ExposeHeader>
    <ExposeHeader>x-oss-request-id</ExposeHeader>
    <MaxAgeSeconds>3600</MaxAgeSeconds>
  </CORSRule>
  <CORSRule>
    <AllowedOrigin>https://admin.example.com</AllowedOrigin>
    <AllowedMethod>POST</AllowedMethod>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <ExposeHeader>ETag</ExposeHeader>
    <MaxAgeSeconds>3600</MaxAgeSeconds>
  </CORSRule>
  <CORSRule>
    <AllowedOrigin>http://localhost:5173</AllowedOrigin>
    <AllowedOrigin>http://localhost:5174</AllowedOrigin>
    <AllowedMethod>POST</AllowedMethod>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedMethod>PUT</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <ExposeHeader>ETag</ExposeHeader>
    <MaxAgeSeconds>3600</MaxAgeSeconds>
  </CORSRule>
</CORSConfiguration>
```

本地开发使用其他端口时，需同步添加对应 `http://localhost:端口`。CORS 未配置时，浏览器网络面板中的 OSS 直传请求会显示失败（红色），但 OSS 可能已收到文件，导致对象残留。

3. 建议开启防盗链白名单（站点域名）。
4. 不建议在公共读 Bucket 中存放密钥、私人文档等敏感资源。
5. 自定义域名 + CDN 时，将 `OSS_PUBLIC_BASE_URL` 配置为 CDN 地址。

## 5. 文件引用检查

删除 `sys_file` 记录前会检查：

- 文章封面 / 正文
- 作品封面 / 正文
- 实验室封面 / 正文
- 笔记正文
- Banner PC / 移动端图片
- 站点配置值（Logo、Favicon、分享图等）
- 用户头像

存在引用时返回 `400` 并提示引用数量；解除引用后才可删除 OSS 对象与数据库记录。

## 6. 本地模式

开发环境未配置 OSS 时自动降级为本地存储：

- 上传接口：`POST /api/v1/admin/files/local-upload`
- 静态访问：`http://localhost:8080/uploads/...`
- 生产环境建议使用 OSS 或独立对象存储，避免应用服务器磁盘成为瓶颈。
