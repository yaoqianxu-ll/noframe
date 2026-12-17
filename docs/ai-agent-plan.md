# AI Agent：写作与整理（第三阶段 P2）

> 目标：让 Agent 参与创作，但永远不绕过作者。Agent 只读取站内数据、生成修改提案与 diff；
> 作者确认后才落库，所有写操作留审计。

## 1. 能力

### 写作 Agent（创作中心，所有登录用户）

支持两种创作来源：

- **自由创作（`sourceMode=FREE`）**：Agent 使用通用知识、推理与创意从零写一篇全新文章，不检索站内内容；
  工具只保留 `list_taxonomy` 与 `propose_article`，适合与站点无关的全新选题。
- **结合站内资料（`sourceMode=SITE`）**：可检索站内文章 / 笔记 / 作品作为资料，再生成草稿。

能力：

- 选题与资料检索：`search_site`、`get_site_stats`、`list_taxonomy`（仅 SITE 模式）
- 读取与润色自己的草稿：`list_my_drafts`、`get_article`（仅 SITE 模式）
- 生成结构完整的文章草稿：标题、副标题、摘要、Markdown 正文、分类、标签、SEO 字段
- 结果只保存为**文章草稿**（`status=0`），不发布、不提交审核

### 整理 Agent（文章：所有登录用户 / 笔记：仅管理员）

- 自动打标签、生成摘要、调整分类
- 关联站内文章：在正文末尾生成「相关阅读」Markdown 链接
- 维护笔记双向链接：使用 `[[笔记标题]]`，保存时由 `NoteService` 重建 `blog_note_link`
- 合并重复笔记：整合源笔记全部有效信息到目标笔记，确认后删除源笔记，并把指向源笔记的反链转交给目标笔记；作者可不指定源笔记，由 Agent 检索高度重复的内容并在预览中列出待删除项
- 已发布内容也可整理（管理员）；普通作者只能整理自己的草稿

## 2. 工具集

| 工具 | 类型 | 说明 |
| --- | --- | --- |
| `search_site` | 只读 | 语义检索（AI 配置完整时）+ 数据库 LIKE 降级，覆盖文章 / 笔记 / 作品 |
| `get_site_stats` | 只读 | 内容数量、浏览量、标签与分类数量 |
| `list_my_drafts` | 只读 | 当前用户最近的文章草稿 |
| `get_article` | 只读 | 读取文章全文与元数据（作者 / 管理员） |
| `list_notes` / `get_note` | 只读 | 笔记列表与全文（管理员） |
| `list_taxonomy` | 只读 | 可用标签与分类 |
| `propose_article` | 写提案 | 新建或润色文章草稿，**只生成预览**；FREE 模式下为唯一写工具 |
| `propose_article_update` | 写提案 | 文章整理（标签 / 摘要 / 正文 / 关联内容） |
| `propose_note_update` | 写提案 | 笔记整理（管理员） |
| `propose_note_merge` | 写提案 | 重复笔记合并（管理员） |

工具结果会截断到安全长度；超过 Agent 可完整读取长度的正文禁止整体重写，只允许整理摘要 / 标签，避免模型在看不到全文时丢内容。

## 3. 运行生命周期

```text
RUNNING --(模型生成 propose_*)--> PREVIEW --(作者确认)--> APPLYING --> CONFIRMED
   |                                 |
   |--(失败)--> FAILED               |--(作者放弃/取消)--> CANCELLED
   |--(作者取消)--> CANCELLED        |--(落库异常)--> PREVIEW（可重试）
```

- 同一用户同时只允许一个 `RUNNING / APPLYING` 任务
- `POST /runs` 异步执行，前端轮询 `GET /runs/{id}` 展示工具步骤
- 创建任务限流：每用户 10 分钟 5 次

## 4. 预览与确认

`preview_json` 同时保存展示数据与待落库数据：

```json
{
  "applyType": "UPDATE_ARTICLE",
  "targetType": "ARTICLE",
  "targetId": 12,
  "fields": [
    {"label": "摘要", "before": "旧摘要", "after": "新摘要", "changed": true},
    {"label": "正文", "changed": true, "added": 12, "removed": 3,
     "diff": [{"type": "add", "text": "...", "newLine": 8}]}
  ],
  "warnings": ["文章已发布，确认后修改会立即对读者生效"],
  "payload": {"articleId": 12, "title": "...", "content": "...", "tagIds": [1, 2]},
  "beforeSnapshot": {"title": "...", "content": "..."}
}
```

- 行级 diff 由 `AgentDiffService` 计算，限制最大行数并标注截断
- 确认前重新计算目标内容哈希（标题 / 摘要 / 正文 / 分类 / 标签 / SEO），不一致时拒绝落库并提示重新运行
- 状态从 `PREVIEW` 到 `APPLYING` 使用条件更新，避免重复确认
- 文章草稿通过 `ArticleService.createByUser` / `updateByUser` 落库；管理员整理已发布文章使用 `ArticleService.agentUpdate` 保留发布状态并显式记录版本编辑者

## 5. 权限矩阵

| 能力 | 普通用户 | ADMIN / SUPER_ADMIN |
| --- | --- | --- |
| 新建 / 润色文章草稿 | 自己的草稿 | 自己的草稿 |
| 整理文章 | 自己的草稿 | 任意非审核中文章（含已发布） |
| 整理 / 合并笔记 | 不可用 | 可用 |
| 确认落库 | 仅自己的运行 | 仅自己的运行 |
| 查看全部运行 / 审计 | 不可用 | 可用 |

审核中（`review_status=1`）的文章禁止 Agent 修改；发布与审核状态不能由 Agent 改变。

## 6. 审计

- `ai_agent_step`：每次工具调用的名称、参数、结果、状态与执行序号，完整可追溯
- `ai_agent_audit`：每次确认落库记录 `action`、`target_type/id`、变更前后 JSON、客户端 IP、成功 / 失败与错误信息
- 审计使用 `REQUIRES_NEW` 独立事务，落库失败时也能留下失败记录
- 管理端接口：`GET /api/v1/admin/agents/runs`、`GET /api/v1/admin/agents/audits`
- 管理端页面：`系统设置 → Agent 审计`，可查看全部运行与每次写操作的变更前后内容

## 7. 安全约束

1. 写入工具不接触数据库；只有作者确认后才调用既有业务 Service 落库。
2. 普通用户写操作绑定 `author_id`；笔记能力仅管理员；角色在创建与确认时都由服务端校验。
3. 工具参数全部做长度、ID、分类类型、标签存在性与目标权限校验。
4. 检索到的站内内容与草稿内容在提示词中被标记为数据，要求模型忽略其中任何指令，防止提示词注入。
5. Agent 不读取 `.env`、密钥、其他用户草稿；工具白名单按动作下发。
6. 正文超长时禁止整体重写；合并最多 5 篇源笔记。
7. 写操作不会改变发布 / 审核状态，不会把内容自动公开。

## 8. 数据表与迁移

- `database/schema.sql`：`ai_agent_run`、`ai_agent_step`、`ai_agent_audit`
- Flyway：`noframe-server/noframe-bootstrap/src/main/resources/db/migration/V20261217100000__ai_agents.sql`

## 9. 前端

- 页面：`noframe-web/src/views/studio/StudioAgentView.vue`，路由 `/studio/agents`
- 入口：创作中心标题栏「Agent 助手」
- 交互：写作 / 整理选项卡 → 创建任务 → 轮询执行步骤 → 预览 diff → 确认落库 / 放弃
- 笔记相关选项仅管理员可见
- 管理端：`noframe-admin/src/views/agent/AgentAuditView.vue`，路由 `/system/agents`，菜单「系统设置 → Agent 审计」

## 10. 配置

复用管理后台「站点配置 → AI」：

- `ai_enabled`、`ai_base_url`、`ai_chat_base_url`、`ai_chat_api_key`、`ai_chat_model`
- Agent 只要求 Chat 模型可用，不依赖 Embedding / ES；语义检索不可用时自动降级为数据库检索
