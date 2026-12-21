#!/usr/bin/env node
/**
 * NOFRAME MCP Server
 *
 * 让外部 AI 客户端（Claude Desktop / Alma 等）通过 Model Context Protocol
 * 检索、读取 NOFRAME 站内内容（文章 / 笔记 / 专栏 / 作品 / 实验室 / 标签）。
 *
 * 所有数据来自 NOFRAME 后端公开接口 `${NOFRAME_API_BASE}/api/v1/...`，
 * 统一响应结构为 { code, message, data }。
 */

import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { z } from "zod";

// ---------------------------------------------------------------------------
// 配置
// ---------------------------------------------------------------------------

const DEFAULT_API_BASE = "https://noframe.bikeshare.online";
const API_BASE = (process.env.NOFRAME_API_BASE || DEFAULT_API_BASE).replace(/\/+$/, "");
const REQUEST_TIMEOUT_MS = 15_000;

// ---------------------------------------------------------------------------
// HTTP 客户端
// ---------------------------------------------------------------------------

/**
 * 请求 `${API_BASE}/api/v1/...`，返回统一响应里的 `data` 字段。
 *
 * - 单请求超时 15s；
 * - HTTP 非 2xx 或业务 code !== 200 时抛出带上下文信息的错误。
 */
async function apiGet(path, params = {}) {
  const url = new URL(`${API_BASE}${path}`);
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== "") {
      url.searchParams.set(key, String(value));
    }
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  let response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: { Accept: "application/json" },
      signal: controller.signal,
    });
  } catch (error) {
    if (error.name === "AbortError") {
      throw new Error(
        `请求超时（>${REQUEST_TIMEOUT_MS / 1000}s）：GET ${url.pathname}${url.search}`
      );
    }
    throw new Error(
      `无法连接 NOFRAME API（${API_BASE}）：${error.message}`
    );
  } finally {
    clearTimeout(timer);
  }

  const raw = await response.text();
  let payload;
  try {
    payload = raw ? JSON.parse(raw) : null;
  } catch {
    throw new Error(
      `NOFRAME API 返回了非 JSON 响应（HTTP ${response.status}）：${raw.slice(0, 200)}`
    );
  }

  if (!response.ok) {
    const message =
      payload && payload.message ? payload.message : response.statusText;
    throw new Error(
      `NOFRAME API 请求失败（HTTP ${response.status}）：${message}`
    );
  }

  if (!payload || payload.code !== 200) {
    const code = payload && payload.code !== undefined ? payload.code : "未知";
    const message =
      payload && payload.message ? payload.message : "未知错误";
    throw new Error(`NOFRAME API 返回错误（code ${code}）：${message}`);
  }

  return payload.data;
}

// ---------------------------------------------------------------------------
// 格式化工具（输出可读 markdown，而非整坨 JSON）
// ---------------------------------------------------------------------------

/** 去除全文检索高亮标记 [[H]]文字[[/H]]，只保留纯文本。 */
function stripHighlight(text) {
  if (!text) return "";
  return String(text).replace(/\[\[H\]\]/g, "").replace(/\[\[\/H\]\]/g, "");
}

/** 安全取字符串，空值回退占位符。 */
function orDash(value) {
  if (value === undefined || value === null || value === "") return "-";
  return value;
}

/** 把标签数组（TagVO[] 或 string[]）格式化为 "a, b, c"。 */
function formatTags(tags) {
  if (!Array.isArray(tags) || tags.length === 0) return "-";
  return tags
    .map((tag) => (typeof tag === "string" ? tag : tag && tag.name))
    .filter(Boolean)
    .join(", ");
}

/** 站内内容链接。 */
function contentLink(type, slug) {
  if (!slug) return null;
  const encodedSlug = encodeURIComponent(String(slug));
  switch (String(type || "").toUpperCase()) {
    case "ARTICLE":
      return `${API_BASE}/journal/${encodedSlug}`;
    case "NOTE":
      return `${API_BASE}/notes/${encodedSlug}`;
    case "PROJECT":
      return `${API_BASE}/works/${encodedSlug}`;
    case "LAB":
      return `${API_BASE}/lab/${encodedSlug}`;
    case "SERIES":
      return `${API_BASE}/series/${encodedSlug}`;
    default:
      return null;
  }
}

/** 分页信息头。 */
function paginationLine(data) {
  if (!data || typeof data !== "object") return "";
  const { total, page, pageSize, pages } = data;
  if (total === undefined) return "";
  return `共 ${total} 条 / 第 ${page ?? 1} 页，每页 ${pageSize ?? "-"} 条，共 ${pages ?? "-"} 页`;
}

/** 检索结果 markdown。 */
function formatSearch(data, keyword) {
  const records = (data && data.records) || [];
  const head = `# 全站检索：${keyword}`;
  if (records.length === 0) {
    return `${head}\n\n没有找到相关内容。\n\n${paginationLine(data)}`;
  }
  const lines = [head, "", paginationLine(data), ""];
  records.forEach((item, index) => {
    const link = contentLink(item.type, item.slug);
    lines.push(`## ${index + 1}. [${orDash(item.type)}] ${orDash(item.title)}`);
    lines.push(`- 摘要：${orDash(stripHighlight(item.summary) || stripHighlight(item.highlightSummary))}`);
    lines.push(`- 分类：${orDash(item.categoryName)}`);
    lines.push(`- 标签：${formatTags(item.tags)}`);
    lines.push(`- 作者：${orDash(item.authorName)}`);
    lines.push(`- 发布时间：${orDash(item.publishTime)}`);
    if (item.viewCount !== undefined && item.viewCount !== null) {
      lines.push(`- 阅读量：${item.viewCount}`);
    }
    if (link) lines.push(`- 链接：${link}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 文章列表 markdown。 */
function formatArticleList(data) {
  const records = (data && data.records) || [];
  const head = "# 文章列表";
  if (records.length === 0) {
    return `${head}\n\n没有找到文章。\n\n${paginationLine(data)}`;
  }
  const lines = [head, "", paginationLine(data), ""];
  records.forEach((item, index) => {
    lines.push(`## ${index + 1}. ${orDash(item.title)}`);
    lines.push(`- slug：${orDash(item.slug)}`);
    lines.push(`- 摘要：${orDash(item.summary)}`);
    lines.push(`- 分类：${orDash(item.categoryName)}`);
    lines.push(`- 标签：${formatTags(item.tags)}`);
    lines.push(`- 发布时间：${orDash(item.publishTime)}`);
    lines.push(`- 链接：${contentLink("ARTICLE", item.slug) || "-"}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 文章详情 markdown。 */
function formatArticleDetail(data) {
  const author =
    data.authorNickname || data.authorUsername || "-";
  const lines = [
    `# ${orDash(data.title)}`,
    "",
    `- slug：${orDash(data.slug)}`,
  ];
  if (data.subtitle) lines.push(`- 副标题：${data.subtitle}`);
  lines.push(`- 作者：${author}`);
  lines.push(`- 发布时间：${orDash(data.publishTime)}`);
  lines.push(`- 分类：${orDash(data.categoryName)}`);
  if (data.seriesTitle) {
    const sl = contentLink("SERIES", data.seriesSlug);
    lines.push(`- 专栏：${data.seriesTitle}${sl ? `（${sl}）` : ""}`);
  }
  lines.push(`- 标签：${formatTags(data.tags)}`);
  lines.push(`- 摘要：${orDash(data.summary)}`);
  lines.push(`- 链接：${contentLink("ARTICLE", data.slug) || "-"}`);
  lines.push("", "---", "", "## 正文", "", data.content || "_（无正文内容）_");
  return lines.join("\n");
}

/** 笔记列表 markdown。 */
function formatNoteList(data) {
  const records = (data && data.records) || [];
  const head = "# 笔记列表";
  if (records.length === 0) {
    return `${head}\n\n没有找到笔记。\n\n${paginationLine(data)}`;
  }
  const lines = [head, "", paginationLine(data), ""];
  records.forEach((item, index) => {
    lines.push(`## ${index + 1}. ${orDash(item.title)}`);
    lines.push(`- slug：${orDash(item.slug)}`);
    lines.push(`- 摘要：${orDash(item.summary)}`);
    lines.push(`- 分类：${orDash(item.categoryName)}`);
    lines.push(`- 标签：${formatTags(item.tags)}`);
    lines.push(`- 发布时间：${orDash(item.publishTime)}`);
    lines.push(`- 链接：${contentLink("NOTE", item.slug) || "-"}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 笔记详情 markdown。 */
function formatNoteDetail(data) {
  const lines = [
    `# ${orDash(data.title)}`,
    "",
    `- slug：${orDash(data.slug)}`,
    `- 发布时间：${orDash(data.publishTime)}`,
    `- 分类：${orDash(data.categoryName)}`,
    `- 标签：${formatTags(data.tags)}`,
    `- 摘要：${orDash(data.summary)}`,
    `- 链接：${contentLink("NOTE", data.slug) || "-"}`,
    "",
    "---",
    "",
    "## 正文",
    "",
    data.content || "_（无正文内容）_",
  ];
  return lines.join("\n");
}

/** 专栏列表 markdown。 */
function formatSeriesList(data) {
  const records = Array.isArray(data) ? data : (data && data.records) || [];
  const head = "# 专栏列表";
  if (records.length === 0) return `${head}\n\n暂无专栏。`;
  const lines = [head, ""];
  records.forEach((item, index) => {
    lines.push(`## ${index + 1}. ${orDash(item.title)}`);
    lines.push(`- slug：${orDash(item.slug)}`);
    lines.push(`- 简介：${orDash(item.description)}`);
    lines.push(`- 文章数：${orDash(item.articleCount)}`);
    lines.push(`- 链接：${contentLink("SERIES", item.slug) || "-"}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 专栏详情 markdown。 */
function formatSeriesDetail(data) {
  const series = (data && data.series) || {};
  const articles = (data && data.articles) || [];
  const lines = [
    `# ${orDash(series.title)}`,
    "",
    `- slug：${orDash(series.slug)}`,
    `- 简介：${orDash(series.description)}`,
    `- 文章数：${orDash(series.articleCount)}`,
    `- 链接：${contentLink("SERIES", series.slug) || "-"}`,
    "",
    `## 专栏文章（${articles.length}）`,
    "",
  ];
  if (articles.length === 0) {
    lines.push("暂无文章。");
  } else {
    articles.forEach((item, index) => {
      lines.push(`### ${index + 1}. ${orDash(item.title)}`);
      lines.push(`- 摘要：${orDash(item.summary)}`);
      lines.push(`- 发布时间：${orDash(item.publishTime)}`);
      lines.push(`- 链接：${contentLink("ARTICLE", item.slug) || "-"}`);
      lines.push("");
    });
  }
  return lines.join("\n").trimEnd();
}

/** 作品列表 markdown。 */
function formatProjectList(data) {
  const records = (data && data.records) || [];
  const head = "# 作品列表";
  if (records.length === 0) {
    return `${head}\n\n暂无作品。\n\n${paginationLine(data)}`;
  }
  const lines = [head, "", paginationLine(data), ""];
  records.forEach((item, index) => {
    lines.push(`## ${index + 1}. ${orDash(item.title)}`);
    lines.push(`- slug：${orDash(item.slug)}`);
    lines.push(`- 摘要：${orDash(item.summary)}`);
    lines.push(`- 技术栈：${formatTags(item.techStack)}`);
    lines.push(`- 标签：${formatTags(item.tags)}`);
    if (item.githubUrl) lines.push(`- GitHub：${item.githubUrl}`);
    if (item.demoUrl) lines.push(`- 演示：${item.demoUrl}`);
    lines.push(`- 链接：${contentLink("PROJECT", item.slug) || "-"}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 实验室列表 markdown。 */
function formatLabList(data) {
  const records = (data && data.records) || [];
  const head = "# 实验室项目列表";
  if (records.length === 0) {
    return `${head}\n\n暂无实验室项目。\n\n${paginationLine(data)}`;
  }
  const lines = [head, "", paginationLine(data), ""];
  records.forEach((item, index) => {
    lines.push(`## ${index + 1}. ${orDash(item.title)}`);
    lines.push(`- slug：${orDash(item.slug)}`);
    lines.push(`- 摘要：${orDash(item.summary)}`);
    lines.push(`- 分类：${orDash(item.category)}`);
    lines.push(`- 技术栈：${formatTags(item.techStack)}`);
    lines.push(`- 运行环境：${orDash(item.runtime)}`);
    lines.push(`- 链接：${contentLink("LAB", item.slug) || "-"}`);
    lines.push("");
  });
  return lines.join("\n").trimEnd();
}

/** 实验室详情 markdown。 */
function formatLabDetail(data) {
  const lines = [
    `# ${orDash(data.title)}`,
    "",
    `- slug：${orDash(data.slug)}`,
    `- 分类：${orDash(data.category)}`,
    `- 技术栈：${formatTags(data.techStack)}`,
    `- 运行环境：${orDash(data.runtime)}`,
    `- 摘要：${orDash(data.summary)}`,
  ];
  if (data.demoUrl) lines.push(`- 演示：${data.demoUrl}`);
  lines.push(`- 链接：${contentLink("LAB", data.slug) || "-"}`);
  lines.push("", "---", "", "## 正文", "", data.content || "_（无正文内容）_");
  return lines.join("\n");
}

/** 标签列表 markdown。 */
function formatTagList(data) {
  const records = Array.isArray(data) ? data : (data && data.records) || [];
  if (records.length === 0) return "# 标签列表\n\n暂无标签。";
  const names = records
    .map((tag) => (typeof tag === "string" ? tag : tag && tag.name))
    .filter(Boolean);
  return `# 标签列表（${names.length}）\n\n${names
    .map((name) => `- ${name}`)
    .join("\n")}`;
}

// ---------------------------------------------------------------------------
// 工具处理器包装：把异常统一转成可读的 isError 结果
// ---------------------------------------------------------------------------

function textResult(text) {
  return { content: [{ type: "text", text }] };
}

function safeHandler(fn) {
  return async (...args) => {
    try {
      return textResult(await fn(...args));
    } catch (error) {
      return {
        isError: true,
        content: [
          { type: "text", text: `❌ ${error && error.message ? error.message : String(error)}` },
        ],
      };
    }
  };
}

// ---------------------------------------------------------------------------
// MCP Server 与工具注册
// ---------------------------------------------------------------------------

const server = new McpServer({
  name: "noframe-mcp",
  version: "1.0.0",
});

const SEARCH_TYPE = z
  .enum(["ARTICLE", "NOTE", "PROJECT", "ALL"])
  .optional()
  .describe("限定内容类型：ARTICLE / NOTE / PROJECT，缺省或 ALL 表示全部");

server.registerTool(
  "search_site",
  {
    title: "全站搜索",
    description:
      "在 NOFRAME 全站检索文章、笔记与作品。返回标题、摘要、分类、标签、作者、发布时间与链接。",
    inputSchema: {
      query: z.string().min(1).max(50).describe("搜索关键词（1-50 字符）"),
      type: SEARCH_TYPE,
      limit: z
        .number()
        .int()
        .min(1)
        .max(50)
        .optional()
        .describe("返回条数（1-50，默认 10）"),
    },
  },
  safeHandler(async ({ query, type, limit }) => {
    const data = await apiGet("/api/v1/search", {
      keyword: query,
      type: type && type !== "ALL" ? type : undefined,
      page: 1,
      pageSize: limit ?? 10,
    });
    return formatSearch(data, query);
  })
);

server.registerTool(
  "list_articles",
  {
    title: "文章列表",
    description:
      "分页获取已发布文章列表，可按关键词过滤。返回标题、slug、摘要、发布时间、分类与链接。",
    inputSchema: {
      page: z.number().int().min(1).optional().describe("页码（从 1 开始，默认 1）"),
      pageSize: z
        .number()
        .int()
        .min(1)
        .max(100)
        .optional()
        .describe("每页条数（1-100，默认 10）"),
      keyword: z.string().optional().describe("关键词过滤（可选）"),
    },
  },
  safeHandler(async ({ page, pageSize, keyword }) => {
    const data = await apiGet("/api/v1/articles", {
      page: page ?? 1,
      pageSize: pageSize ?? 10,
      keyword,
    });
    return formatArticleList(data);
  })
);

server.registerTool(
  "get_article",
  {
    title: "文章详情",
    description:
      "按 slug 获取单篇已发布文章的详情：标题、作者、发布时间、标签、摘要与 markdown 正文。",
    inputSchema: {
      slug: z.string().min(1).describe("文章 slug"),
    },
  },
  safeHandler(async ({ slug }) => {
    const data = await apiGet(`/api/v1/articles/slug/${encodeURIComponent(slug)}`);
    return formatArticleDetail(data);
  })
);

server.registerTool(
  "list_notes",
  {
    title: "笔记列表",
    description:
      "分页获取已发布笔记列表，可按关键词过滤。返回标题、slug、摘要、发布时间、分类与链接。",
    inputSchema: {
      page: z.number().int().min(1).optional().describe("页码（从 1 开始，默认 1）"),
      pageSize: z
        .number()
        .int()
        .min(1)
        .max(100)
        .optional()
        .describe("每页条数（1-100，默认 10）"),
      keyword: z.string().optional().describe("关键词过滤（可选）"),
    },
  },
  safeHandler(async ({ page, pageSize, keyword }) => {
    const data = await apiGet("/api/v1/notes", {
      page: page ?? 1,
      pageSize: pageSize ?? 10,
      keyword,
    });
    return formatNoteList(data);
  })
);

server.registerTool(
  "get_note",
  {
    title: "笔记详情",
    description:
      "按 slug 获取单篇已发布笔记的详情：标题、发布时间、标签、摘要与 markdown 正文。",
    inputSchema: {
      slug: z.string().min(1).describe("笔记 slug"),
    },
  },
  safeHandler(async ({ slug }) => {
    const data = await apiGet(`/api/v1/notes/slug/${encodeURIComponent(slug)}`);
    return formatNoteDetail(data);
  })
);

server.registerTool(
  "list_series",
  {
    title: "专栏列表",
    description: "获取全部展示中的专栏，返回标题、slug、简介、文章数与链接。",
    inputSchema: {},
  },
  safeHandler(async () => {
    const data = await apiGet("/api/v1/series");
    return formatSeriesList(data);
  })
);

server.registerTool(
  "get_series",
  {
    title: "专栏详情",
    description: "按 slug 获取专栏详情及其文章列表。",
    inputSchema: {
      slug: z.string().min(1).describe("专栏 slug"),
    },
  },
  safeHandler(async ({ slug }) => {
    const data = await apiGet(`/api/v1/series/${encodeURIComponent(slug)}`);
    return formatSeriesDetail(data);
  })
);

server.registerTool(
  "list_projects",
  {
    title: "作品列表",
    description:
      "分页获取已发布作品列表。返回标题、slug、摘要、技术栈、标签、仓库/演示链接与站内链接。",
    inputSchema: {
      page: z.number().int().min(1).optional().describe("页码（从 1 开始，默认 1）"),
      pageSize: z
        .number()
        .int()
        .min(1)
        .max(100)
        .optional()
        .describe("每页条数（1-100，默认 12）"),
      featured: z.boolean().optional().describe("仅看精选作品（可选）"),
    },
  },
  safeHandler(async ({ page, pageSize, featured }) => {
    const data = await apiGet("/api/v1/projects", {
      page: page ?? 1,
      pageSize: pageSize ?? 12,
      featured,
    });
    return formatProjectList(data);
  })
);

server.registerTool(
  "list_lab",
  {
    title: "实验室列表",
    description:
      "分页获取已发布的实验室项目列表，可按分类过滤。返回标题、slug、摘要、分类、技术栈、运行环境与链接。",
    inputSchema: {
      page: z.number().int().min(1).optional().describe("页码（从 1 开始，默认 1）"),
      pageSize: z
        .number()
        .int()
        .min(1)
        .max(100)
        .optional()
        .describe("每页条数（1-100，默认 12）"),
      category: z.string().optional().describe("按分类过滤（可选）"),
    },
  },
  safeHandler(async ({ page, pageSize, category }) => {
    const data = await apiGet("/api/v1/labs", {
      page: page ?? 1,
      pageSize: pageSize ?? 12,
      category,
    });
    return formatLabList(data);
  })
);

server.registerTool(
  "get_lab",
  {
    title: "实验室详情",
    description: "按 slug 获取单个实验室项目的详情与 markdown 正文。",
    inputSchema: {
      slug: z.string().min(1).describe("实验室项目 slug"),
    },
  },
  safeHandler(async ({ slug }) => {
    const data = await apiGet(`/api/v1/labs/slug/${encodeURIComponent(slug)}`);
    return formatLabDetail(data);
  })
);

server.registerTool(
  "list_tags",
  {
    title: "标签列表",
    description: "获取站内全部标签名称。",
    inputSchema: {},
  },
  safeHandler(async () => {
    const data = await apiGet("/api/v1/tags");
    return formatTagList(data);
  })
);

// ---------------------------------------------------------------------------
// 启动（stdio 传输）
// ---------------------------------------------------------------------------

async function main() {
  const transport = new StdioServerTransport();
  await server.connect(transport);
  // 日志走 stderr，避免污染 stdio 上的 JSON-RPC 通道。
  console.error(
    `noframe-mcp 已启动（stdio）。API 基地址：${API_BASE}`
  );
}

main().catch((error) => {
  console.error("noframe-mcp 启动失败：", error);
  process.exit(1);
});
