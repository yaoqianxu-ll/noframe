# 全站全文检索方案

## 1. 目标

在一套搜索入口中检索文章（Journal）、笔记（Notes）与作品（Works），支持：

- 标题、摘要、正文的全文匹配；
- 中文分词与命中高亮；
- 按内容类型筛选；
- 分页、按相关度排序；
- Elasticsearch 不可用时自动回退 MySQL，搜索接口不中断。

实验室（Lab）暂不纳入全站检索，保持在 Lab 页面内浏览。

## 2. 技术选型

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| Easy-Es | 3.0.2 | Elasticsearch ORM，API 与 MyBatis-Plus 一致，索引自动托管 |
| Elasticsearch | 7.17.28 | 单节点即可；Easy-Es 3.x 内置 Java Client 为 7.17.28 |
| Spring Boot | 3.3.7 | Easy-Es 3.x 提供 Spring Boot 3 自动配置 |

`noframe-server/pom.xml` 通过覆盖 Spring Boot BOM 的 `elasticsearch-client.version`，把
`co.elastic.clients:elasticsearch-java` 与 `org.elasticsearch.client:elasticsearch-rest-client`
统一固定为 `7.17.28`，避免 Spring Boot 默认的 8.x 客户端与 Easy-Es 不兼容。

## 3. 索引模型

文章、笔记、作品共用一个索引 `noframe_search`，文档主键为 `类型小写_业务主键`（例如
`article_12`、`note_3`、`project_7`）。

| 字段 | ES 类型 | 说明 |
| --- | --- | --- |
| `id` | keyword | 文档主键 |
| `type` | keyword | `ARTICLE` / `NOTE` / `PROJECT` |
| `bizId` | long | 业务表主键 |
| `title` | text（standard） | 标题，参与高亮 |
| `summary` | text（standard） | 摘要，参与高亮 |
| `content` | text（standard） | 清洗 Markdown 后的正文，参与高亮 |
| `slug` | keyword | 详情页路由 |
| `cover` | keyword（不索引） | 封面图 |
| `categoryName` | keyword | 分类名 |
| `tags` | keyword | 标签数组 |
| `authorName` | keyword（不索引） | 作者昵称 |
| `publishTime` | date | 发布时间 |
| `viewCount` | long | 阅读量 |
| `highlightTitle` 等 | 不落库 | 高亮结果映射字段 |

索引由 Easy-Es 的 `process-index-mode: smoothly` 自动创建、更新和迁移，无需手工建索引。

## 4. 数据同步

```
业务事务提交 ──afterCommit──> SearchIndexService
                                   ├─ 已发布：装配 SearchDocument 并写入 ES
                                   └─ 草稿 / 下线 / 删除：按文档主键删除
```

- `ArticleService`：创建、编辑、审核通过 / 驳回、上下线、作者删除。
- `NoteService`：创建、编辑、上下线、删除。
- `ProjectService`：创建、编辑、上下线、删除。
- 同步在事务提交后执行，数据库回滚不会留下脏索引。
- 索引同步失败只记录日志，不影响内容发布。
- 应用启动后异步检查索引：索引为空时自动全量补齐；ES 未启用或不可达时静默跳过。
- 全量重建接口：`POST /api/v1/admin/search/rebuild`（ADMIN / SUPER_ADMIN）。

## 5. 搜索接口

`GET /api/v1/search?keyword=关键词&type=ARTICLE&page=1&pageSize=10`

| 参数 | 必填 | 说明 |
| --- | --- | --- |
| `keyword` | 是 | 最长 50 字符 |
| `type` | 否 | `ARTICLE` / `NOTE` / `PROJECT`，缺省或 `ALL` 表示全部 |
| `page` | 否 | 默认 1 |
| `pageSize` | 否 | 默认 10，最大 50 |

检索策略：

- 标题权重 4、摘要权重 2、正文权重 1，按 ES 相关度排序；
- 同时支持英文前缀命中，例如 `types` 可以搜到 `TypeScript`；
- 关键词使用 standard 分词器，无需安装插件；
- 返回 `highlightTitle`、`highlightSummary`、`highlightContent`，命中词以
  `[[H]]…[[/H]]` 包裹。前端按标记切分后用纯文本 + `<mark>` 渲染，不使用 `v-html`，避免 XSS。

## 6. 降级策略

满足以下任一条件时，`SearchService` 回退到 MySQL：

- `easy-es.enable=false`，Mapper 未注册；
- 首次检索出现连接 / 查询异常（随后 30 秒内不再尝试 ES，避免重复等待超时）。

回退时对三张业务表做 `title / summary / content`（作品额外包含 `tech_stack`）的 `LIKE`
匹配，合并后按发布时间倒序分页。单类型最多取 200 条参与合并；数据量较大时建议保持
Elasticsearch 可用。

## 7. 部署

### 开发环境

`deploy/docker-compose.dev.yml` 已包含 Elasticsearch 7.17.28：

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

后端环境变量（`noframe-server/.env`）：

```dotenv
EASY_ES_ENABLED=true
EASY_ES_ADDRESS=localhost:9200
EASY_ES_SCHEMA=http
EASY_ES_USERNAME=
EASY_ES_PASSWORD=
```

### 生产环境

`deploy/docker-compose.yml` 会启动单节点 Elasticsearch，后端通过
`EASY_ES_ADDRESS=elasticsearch:9200` 访问，不对外暴露 9200 端口。可按机器内存调整
`EASY_ES_JAVA_OPTS`（默认为 `-Xms512m -Xmx512m`）。

### 可选：启用 IK 中文分词

默认使用 standard 分词器，因此无需安装插件。若希望更准确的中文分词：

1. 为 Elasticsearch 安装与 7.17.28 对应的 IK 插件；
2. 把 `SearchDocument` 中 `title / summary / content` 的 `Analyzer.STANDARD` 改为
   `Analyzer.IK_SMART`；
3. 调用 `POST /api/v1/admin/search/rebuild`，让 Easy-Es 按新映射重建索引。

## 8. 已知边界

- 索引中的分类名、标签、作者昵称是写入时的快照。重命名分类 / 标签或修改昵称后，需调用后台重建接口刷新展示字段。
- MySQL 兜底检索在“全部”类型下每类最多参与 200 条合并，超出部分不会出现在后续分页；数据量增长后应保持 Elasticsearch 可用。
- 默认 standard 分词器按字切分中文，召回优先于精确短语；对分词要求高时按第 7 节启用 IK。
- 实验室（Lab）暂未进入统一索引。

## 9. 验证

后端启动日志出现下面这行，表示 Easy-Es 已成功连上 Elasticsearch：

```text
Elasticsearch client connected successfully, address=localhost:9200
```

若出现 `Elasticsearch client connection failed`，搜索会自动回退 MySQL，请检查 ES 地址与容器状态。

每次搜索还会输出实际使用的检索来源，便于排查：

```text
Search served by Elasticsearch, keyword=types, type=ALL, total=4
Search served by MySQL fallback, keyword=types, type=ALL
```

```bash
# 索引状态
curl "http://localhost:9200/_cat/indices?v"

# 全站检索
curl "http://localhost:8080/api/v1/search?keyword=Spring&page=1&pageSize=5"

# 类型筛选
curl "http://localhost:8080/api/v1/search?keyword=设计&type=ARTICLE"

# 后台重建（需管理员 Token）
curl -X POST "http://localhost:8080/api/v1/admin/search/rebuild" \
  -H "Authorization: Bearer <token>"
```

单元测试：

```bash
cd noframe-server && mvn test -Dtest='Search*Test'
```
