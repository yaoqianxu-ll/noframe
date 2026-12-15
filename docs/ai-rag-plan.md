# 语义检索与站内 RAG 方案

## 1. 目标

- 在关键词检索之外，提供按语义相似度召回站内已发布内容的能力。
- 基于召回片段做站内问答，答案必须携带参考来源，资料不足时明确说明。
- 所有模型配置在管理后台维护，前台不接触密钥；AI 未配置或索引未建立时优雅降级。

## 2. 技术路线

- **Elasticsearch 7.17**：`dense_vector` + `script_score` 精确余弦检索（7.x 没有 8.x 的原生 kNN；个人站语料规模足够）。
- **BM25 + 向量混合召回**：分别取关键词与向量结果，使用 RRF（Reciprocal Rank Fusion）融合。
- **OpenAI 兼容接口**：Embedding 与 Chat 均通过标准 `/embeddings`、`/chat/completions` 调用，可接硅基流动、通义、智谱、DeepSeek 或本地 Ollama。
- **SSE 流式回答**：`POST /api/v1/ai/ask` 通过 `SseEmitter` 返回 `sources` / `token` / `error` / `done` 事件。
- **多轮记忆**：请求可携带最近若干条 `history`（`role` / `content`），前端把对话保存在浏览器 localStorage，并随每次提问发送；模型可以自然对话，检索到站内资料时再作为 RAG 上下文注入。

## 3. 管理配置

后台「系统设置 → AI / 语义检索」：

| 配置键 | 说明 |
| --- | --- |
| `ai_enabled` | 总开关 |
| `ai_base_url` | OpenAI 兼容 Base URL，例如 `https://api.siliconflow.cn/v1` |
| `ai_api_key` | 共用 API Key（password，不回显；本地 Ollama 可留空） |
| `ai_embedding_model` | Embedding 模型，例如 `BAAI/bge-m3` |
| `ai_embedding_dim` | 向量维度，必须与模型一致（bge-m3 为 1024） |
| `ai_chat_base_url` / `ai_chat_api_key` | 可选，Chat 使用独立服务时填写 |
| `ai_chat_model` | Chat 模型，例如 `deepseek-ai/DeepSeek-V3` |
| `ai_top_k` | RAG 返回片段数（1–10） |
| `ai_min_score` | 向量相似度下限（0–1） |
| `ai_system_prompt` | 可选系统提示词，留空使用内置约束 |

密钥字段沿用站点配置的 password 机制：已配置时返回掩码，留空表示不修改；AI 分组不会下发到公开配置接口。

## 4. 索引模型

索引：`noframe_ai_chunks`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `chunkId` | keyword | `类型_业务ID_序号` |
| `contentType` / `bizId` / `slug` | keyword / long / keyword | 跳转与删除 |
| `title` / `heading` / `content` | text | BM25 与 RAG 上下文 |
| `url` | keyword（不索引） | 前台地址 |
| `publishTime` / `viewCount` | keyword / long（不索引） | 展示信息 |
| `embedding` | dense_vector | 维度来自配置，余弦相似度 |

切片规则见 `MarkdownChunker`：按 H2/H3 标题路径与约 560 字切分，代码块不会误判标题。

## 5. 索引维护

- 后台按钮「重建语义索引」异步执行，可在状态中查看进度与片段数。
- 文章 / 笔记 / 作品发布或修改后，`SearchIndexService` 会触发对应内容的增量更新（先按 `contentType + bizId` 删除旧片段，再向量化写入）。
- 语义索引不存在时增量更新会跳过，提示管理员先重建。
- 修改 Embedding 模型或维度后必须重建索引。

## 6. 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/ai/status` | 公开可用状态（不含错误详情与密钥） |
| GET | `/api/v1/ai/search?query=&type=&limit=` | 混合语义检索 |
| POST | `/api/v1/ai/ask` | 多轮对话 + 站内 RAG，SSE 流式；支持 `history` 字段 |
| GET | `/api/v1/admin/ai/status` | 后台索引状态与最近消息 |
| POST | `/api/v1/admin/ai/reindex` | 异步重建索引 |

限流：语义检索 30 次/分钟/IP，问答 5 次/分钟/IP；Redis 不可用时放行。

## 7. 前端

- `/ask`：独立 AI 工作台页面（不套用前台导航 / 页脚），复刻 knowin-front 的桌面 / 移动端 AI 对话界面；支持左侧导航与对话历史、新建/切换/删除会话、流式输出、停止生成、`/ask?q=...` 自动提问；会话由 `modules/ai/utils/local-conversations.ts` 保存在浏览器 localStorage（`noframe_ai_workspace_conversations_v1`），每次请求携带最近 20 条历史。
- 回答有站内命中时展示参考来源；没有命中时正常回答，不显示来源块。
- `/search`：AI 可用时显示「关键词 / 语义」切换；语义失败自动回退关键词检索。
- AI 未启用或索引为空时，说明当前状态并引导到关键词搜索。

## 8. 降级与边界

- AI 关闭 / 配置不完整：接口返回明确提示，前台隐藏语义模式。
- Embedding 调用失败：语义检索降级为 BM25；RAG 检索失败不会阻断普通对话。
- ES 不可用：搜索接口提示语义索引服务不可用，原有全站关键词检索不受影响。
- 只索引已发布文章、笔记、作品；草稿与后台接口不会进入模型上下文。
- 对话历史由浏览器本地保存，不写入服务端数据库；换设备或清空浏览器数据后不会同步。单次请求最多携带最近 20 条历史消息。
