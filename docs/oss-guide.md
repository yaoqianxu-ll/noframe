# NOFRAME OSS 文件存储指南

## 1. 存储模型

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

## 2. 环境变量

```bash
OSS_ENABLED=true
OSS_ENDPOINT=oss-cn-hangzhou.aliyuncs.com
OSS_ACCESS_KEY_ID=...
OSS_ACCESS_KEY_SECRET=...
OSS_BUCKET=noframe-public
OSS_PUBLIC_BASE_URL=https://cdn.example.com   # 可选，绑定自定义域名时填写
```

未启用 OSS（`OSS_ENABLED=false`）时使用本地存储：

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
2. CORS 配置（允许管理后台域名）：

```xml
<CORSConfiguration>
  <CORSRule>
    <AllowedOrigin>https://admin.example.com</AllowedOrigin>
    <AllowedMethod>POST</AllowedMethod>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <MaxAgeSeconds>3600</MaxAgeSeconds>
  </CORSRule>
</CORSConfiguration>
```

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
