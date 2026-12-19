# noframe-mcp

[![npm version](https://img.shields.io/npm/v/noframe-mcp?logo=npm&color=CB3837)](https://www.npmjs.com/package/noframe-mcp)
[![npm downloads](https://img.shields.io/npm/dm/noframe-mcp?color=CB3837)](https://www.npmjs.com/package/noframe-mcp)
[![node](https://img.shields.io/node/v/noframe-mcp)](https://nodejs.org/)
[![license](https://img.shields.io/npm/l/noframe-mcp)](./LICENSE)

NOFRAME 的 **MCP (Model Context Protocol) Server**。它把 NOFRAME 站点的公开内容接口
（文章 / 笔记 / 专栏 / 作品 / 实验室 / 标签）封装成标准 MCP 工具，让外部 AI 客户端
——例如 **Claude Desktop**、**Alma** 等——可以直接检索、读取站内内容。

- 传输方式：stdio（本地进程，无需额外端口）
- 数据来源：`${NOFRAME_API_BASE}/api/v1/...`（后端统一响应 `{ code, message, data }`）
- 单请求超时：15 秒
- 所有工具返回**可读的 markdown 文本**，而不是整坨 JSON

## 安装

从 npm 官方源安装（推荐，无需克隆仓库）：

```bash
npm install -g noframe-mcp
# 或免安装直接用 npx
npx -y noframe-mcp
```

> 📦 npm 包主页：<https://www.npmjs.com/package/noframe-mcp>

也可以在 GitHub Packages 找到它：`@yaoqianxu-ll/noframe-mcp`
（`npm install @yaoqianxu-ll/noframe-mcp --registry=https://npm.pkg.github.com`，需配置 GitHub token，推荐优先用 npm 官方源）。

也可以在本仓库内本地运行：

```bash
cd noframe-mcp
npm install
npm start
```

## 环境变量

| 变量 | 是否必填 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `NOFRAME_API_BASE` | 否 | `https://noframe.bikeshare.online` | NOFRAME 后端 API 基地址（会自动去掉末尾的 `/`） |

例如指向本地后端调试：

```bash
NOFRAME_API_BASE=http://localhost:8080 node src/index.js
```

## 快速自测

```bash
# 直接启动（stdio，通常由 MCP 客户端拉起，无需手动运行）
npm start
```

## 在 MCP 客户端中配置

stdio 方式。最省事的是用 `npx -y noframe-mcp`；也可以本机全局安装后用 `noframe-mcp`，或 `node` 指向仓库里的 `src/index.js`。

### 通过 npm 包（推荐）

```json
{
  "mcpServers": {
    "noframe": {
      "command": "npx",
      "args": ["-y", "noframe-mcp"],
      "env": {
        "NOFRAME_API_BASE": "https://noframe.bikeshare.online"
      }
    }
  }
}
```

### 本机仓库路径（开发调试）

`command` 用 `node`，`args` 指向本仓库中的 `src/index.js`（替换为**绝对路径**）。

### Claude Desktop（`claude_desktop_config.json`）

```json
{
  "mcpServers": {
    "noframe": {
      "command": "node",
      "args": ["/absolute/path/to/noframe-mcp/src/index.js"],
      "env": {
        "NOFRAME_API_BASE": "https://noframe.bikeshare.online"
      }
    }
  }
}
```

### Alma

```json
{
  "mcpServers": {
    "noframe": {
      "command": "node",
      "args": ["/absolute/path/to/noframe-mcp/src/index.js"],
      "env": {
        "NOFRAME_API_BASE": "https://noframe.bikeshare.online"
      }
    }
  }
}
```

> 提示：`env` 可省略，此时使用默认的线上站点 `https://noframe.bikeshare.online`。
> 若本机 `node` / `npx` 不在 PATH 中，请换成绝对路径。

## 工具清单

| 工具 | 参数 | 说明 |
| --- | --- | --- |
| `search_site` | `query`（必填）、`type?`（`ARTICLE` / `NOTE` / `PROJECT` / `ALL`）、`limit?`（1-50，默认 10） | 全站检索文章 / 笔记 / 作品 |
| `list_articles` | `page?`、`pageSize?`（1-100）、`keyword?` | 文章分页列表（仅已发布） |
| `get_article` | `slug`（必填） | 文章详情（含 markdown 正文） |
| `list_notes` | `page?`、`pageSize?`（1-100）、`keyword?` | 笔记分页列表（仅已发布） |
| `get_note` | `slug`（必填） | 笔记详情（含 markdown 正文） |
| `list_series` | — | 专栏列表 |
| `get_series` | `slug`（必填） | 专栏详情及其文章列表 |
| `list_projects` | `page?`、`pageSize?`（1-100）、`featured?` | 作品分页列表（仅已发布） |
| `list_lab` | `page?`、`pageSize?`（1-100）、`category?` | 实验室项目分页列表 |
| `get_lab` | `slug`（必填） | 实验室项目详情（含 markdown 正文） |
| `list_tags` | — | 站内全部标签 |

## 对应后端接口

| 工具 | 接口 |
| --- | --- |
| `search_site` | `GET /api/v1/search?keyword=&type=&page=&pageSize=` |
| `list_articles` | `GET /api/v1/articles?page=&pageSize=&keyword=` |
| `get_article` | `GET /api/v1/articles/slug/{slug}` |
| `list_notes` | `GET /api/v1/notes?page=&pageSize=&keyword=` |
| `get_note` | `GET /api/v1/notes/slug/{slug}` |
| `list_series` | `GET /api/v1/series` |
| `get_series` | `GET /api/v1/series/{slug}` |
| `list_projects` | `GET /api/v1/projects?page=&pageSize=&featured=` |
| `list_lab` | `GET /api/v1/labs?page=&pageSize=&category=` |
| `get_lab` | `GET /api/v1/labs/slug/{slug}` |
| `list_tags` | `GET /api/v1/tags` |

## 链接规则

- 文章：`${base}/journal/{slug}`
- 笔记：`${base}/notes/{slug}`
- 作品：`${base}/works/{slug}`
- 实验室：`${base}/lab/{slug}`
- 专栏：`${base}/series/{slug}`
