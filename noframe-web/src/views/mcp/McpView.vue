<template>
  <div class="mcp-page">
    <section v-reveal class="container-nf mcp-hero">
      <LightRays />
      <p class="eyebrow mb-6">MCP / MODEL CONTEXT PROTOCOL / AI ACCESS</p>
      <div class="mcp-hero-row">
        <h1 class="display-title mcp-title">MCP<span class="text-acid">.</span></h1>
        <div class="mcp-hero-side">
          <p>
            NOFRAME 也是一个可以被 AI 直接读到的地方。把 <code>noframe-mcp</code> 加到任何支持
            Model Context Protocol 的客户端里，你的 AI 就能检索、阅读这里的文章、笔记、专栏与作品。
          </p>
          <div class="mcp-actions">
            <a
              class="mcp-btn primary"
              href="https://www.npmjs.com/package/noframe-mcp"
              target="_blank"
              rel="noopener noreferrer"
            >
              <Package :size="15" />
              npm 包
            </a>
            <a
              class="mcp-btn"
              href="https://github.com/yaoqianxu-ll/noframe/tree/main/noframe-mcp"
              target="_blank"
              rel="noopener noreferrer"
            >
              <Github :size="15" />
              源码
            </a>
          </div>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf mcp-section">
      <div class="mcp-label"><span>01</span><p>WHAT IS IT</p></div>
      <div class="mcp-features">
        <article class="mcp-feature">
          <span class="mcp-feature-index">A</span>
          <h2>11 个站内工具</h2>
          <p>全站搜索、文章与笔记列表 / 详情、专栏、作品、实验室项目与标签。返回可读的 markdown 文本，AI 可以直接引用。</p>
        </article>
        <article class="mcp-feature">
          <span class="mcp-feature-index">B</span>
          <h2>只读、公开数据</h2>
          <p>它只是把站点的公开内容接口封装成 MCP 工具，不会写入或修改任何数据。</p>
        </article>
        <article class="mcp-feature">
          <span class="mcp-feature-index">C</span>
          <h2>免部署 · stdio</h2>
          <p>客户端通过 <code>npx</code> 拉起本地进程，不需要端口、域名或服务器。一次请求超时 15 秒。</p>
        </article>
      </div>
    </section>

    <section v-reveal class="container-nf mcp-section">
      <div class="mcp-label"><span>02</span><p>QUICK START</p></div>

      <div class="mcp-steps">
        <div class="mcp-step">
          <div class="mcp-step-head">
            <span class="mcp-step-num">01</span>
            <h3>在本地试一下</h3>
          </div>
          <p class="mcp-step-desc">不用安装任何东西，用 <code>npx</code> 直接把这个 npm 包拉起来。</p>
          <div class="mcp-code">
            <pre><code>{{ installCommand }}</code></pre>
            <button type="button" class="mcp-copy" @click="copy(installCommand, 'install')">
              {{ copied === 'install' ? '已复制' : '复制' }}
            </button>
          </div>
        </div>

        <div class="mcp-step">
          <div class="mcp-step-head">
            <span class="mcp-step-num">02</span>
            <h3>写进客户端的 MCP 配置</h3>
          </div>
          <p class="mcp-step-desc">
            Claude Desktop 的 <code>claude_desktop_config.json</code>、Alma 的
            <code>~/.config/alma/mcp.json</code>，或者任何支持 <code>mcpServers</code> 的客户端都可以用这段配置。
          </p>
          <div class="mcp-code">
            <pre><code>{{ configSnippet }}</code></pre>
            <button type="button" class="mcp-copy" @click="copy(configSnippet, 'config')">
              {{ copied === 'config' ? '已复制' : '复制' }}
            </button>
          </div>
        </div>

        <div class="mcp-step">
          <div class="mcp-step-head">
            <span class="mcp-step-num">03</span>
            <h3>重启或刷新客户端</h3>
          </div>
          <p class="mcp-step-desc">
            客户端会列出 11 个新的工具。之后直接对 AI 说「帮我搜一下站里的 <em>……</em>」，或者「读一下这篇文章」就行。
          </p>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf mcp-section">
      <div class="mcp-label"><span>03</span><p>TOOLS</p></div>
      <div class="mcp-table-wrap">
        <table class="mcp-table">
          <thead>
            <tr>
              <th>工具</th>
              <th>参数</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="tool in tools" :key="tool.name">
              <td><code>{{ tool.name }}</code></td>
              <td class="mcp-params">{{ tool.params }}</td>
              <td>{{ tool.desc }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section v-reveal class="container-nf mcp-section">
      <div class="mcp-label"><span>04</span><p>OPTIONS</p></div>
      <div class="mcp-options">
        <div class="mcp-option-head">
          <code>NOFRAME_API_BASE</code>
          <span>可选 · 默认 https://noframe.bikeshare.online</span>
        </div>
        <p>
          想在本地后端上调试？只要把 <code>env</code> 里的 <code>NOFRAME_API_BASE</code>
          指向你的 API 地址（末尾的 <code>/</code> 会被自动去掉），它就会去读那个站点的内容接口。
        </p>
        <div class="mcp-code">
          <pre><code>{{ localSnippet }}</code></pre>
          <button type="button" class="mcp-copy" @click="copy(localSnippet, 'local')">
            {{ copied === 'local' ? '已复制' : '复制' }}
          </button>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf mcp-foot">
      <p class="eyebrow">READ MORE</p>
      <div class="mcp-foot-links">
        <a
          href="https://www.npmjs.com/package/noframe-mcp"
          target="_blank"
          rel="noopener noreferrer"
        >
          在 npm 查看 noframe-mcp
          <ArrowUpRight :size="15" />
        </a>
        <a
          href="https://github.com/yaoqianxu-ll/noframe/blob/main/noframe-mcp/README.md"
          target="_blank"
          rel="noopener noreferrer"
        >
          阅读完整文档（README）
          <ArrowUpRight :size="15" />
        </a>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ArrowUpRight, Github, Package } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { useSeo } from '@/composables/useSeo'

useSeo(() => ({
  title: 'MCP · AI 接入',
  description:
    'noframe-mcp：让 Claude、Alma 等 AI 客户端通过 Model Context Protocol 检索与阅读 NOFRAME 站内内容的官方 MCP Server。',
  keywords: 'MCP,Model Context Protocol,noframe-mcp,AI,SERVER,npx,Claude,Alma',
  canonical: '/mcp',
}))

const installCommand = 'npx -y noframe-mcp'

const configSnippet = `{
  "mcpServers": {
    "noframe": {
      "command": "npx",
      "args": ["-y", "noframe-mcp"]
    }
  }
}`

const localSnippet = `{
  "mcpServers": {
    "noframe": {
      "command": "npx",
      "args": ["-y", "noframe-mcp"],
      "env": {
        "NOFRAME_API_BASE": "http://localhost:8080"
      }
    }
  }
}`

const tools = [
  { name: 'search_site', params: 'query · type? · limit?', desc: '全站检索文章、笔记与作品' },
  { name: 'list_articles', params: 'page? · pageSize? · keyword?', desc: '已发布文章的分页列表' },
  { name: 'get_article', params: 'slug', desc: '文章详情（含 markdown 正文）' },
  { name: 'list_notes', params: 'page? · pageSize? · keyword?', desc: '已发布笔记的分页列表' },
  { name: 'get_note', params: 'slug', desc: '笔记详情（含 markdown 正文）' },
  { name: 'list_series', params: '—', desc: '全部专栏列表' },
  { name: 'get_series', params: 'slug', desc: '专栏详情及其文章列表' },
  { name: 'list_projects', params: 'page? · pageSize? · featured?', desc: '已发布作品的分页列表' },
  { name: 'list_lab', params: 'page? · pageSize? · category?', desc: '实验室项目的分页列表' },
  { name: 'get_lab', params: 'slug', desc: '实验室项目详情（含 markdown 正文）' },
  { name: 'list_tags', params: '—', desc: '站内全部标签' },
]

const copied = ref('')
let copiedTimer: number | undefined

async function copy(text: string, key: string) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
    } else {
      const el = document.createElement('textarea')
      el.value = text
      el.style.position = 'fixed'
      el.style.opacity = '0'
      document.body.appendChild(el)
      el.select()
      document.execCommand('copy')
      document.body.removeChild(el)
    }
    copied.value = key
    if (copiedTimer) window.clearTimeout(copiedTimer)
    copiedTimer = window.setTimeout(() => {
      copied.value = ''
    }, 1800)
  } catch {
    copied.value = ''
  }
}
</script>

<style scoped>
.mcp-hero {
  position: relative;
  padding-top: 72px;
  padding-bottom: 40px;
}

.mcp-hero-row {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px 48px;
}

.mcp-title {
  font-size: clamp(72px, 14vw, 190px);
}

.mcp-hero-side {
  max-width: 520px;
  padding-bottom: 10px;
}

.mcp-hero-side p {
  margin: 0;
  font-size: 14px;
  line-height: 1.85;
  color: rgb(var(--paper-rgb) / 0.62);
}

.mcp-hero-side code {
  padding: 2px 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
  background: rgb(var(--paper-rgb) / 0.05);
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}

.mcp-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 22px;
}

.mcp-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.82);
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  transition:
    border-color 0.2s ease,
    color 0.2s ease,
    background 0.2s ease;
}

.mcp-btn:hover {
  color: rgb(var(--paper-rgb));
  border-color: rgb(var(--paper-rgb) / 0.4);
}

.mcp-btn.primary {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}

.mcp-btn.primary:hover {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb) / 0.88);
}

.mcp-section {
  padding-top: 44px;
  padding-bottom: 44px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}

.mcp-label {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-bottom: 26px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.5);
}

.mcp-label span {
  color: rgb(var(--acid-rgb));
}

.mcp-features {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.mcp-feature {
  position: relative;
  padding: 22px 22px 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}

.mcp-feature-index {
  position: absolute;
  top: 14px;
  right: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
}

.mcp-feature h2 {
  margin: 0 0 10px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', sans-serif;
  font-size: 18px;
  font-weight: 600;
  color: rgb(var(--paper-rgb));
}

.mcp-feature p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.5);
}

.mcp-feature code,
.mcp-step-desc code,
.mcp-option-head code {
  padding: 1px 5px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11.5px;
  color: rgb(var(--acid-rgb));
  background: rgb(var(--paper-rgb) / 0.05);
}

.mcp-steps {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.mcp-step {
  padding: 22px 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}

.mcp-step-head {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-bottom: 8px;
}

.mcp-step-num {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
}

.mcp-step-head h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', sans-serif;
  font-size: 17px;
  font-weight: 600;
  color: rgb(var(--paper-rgb));
}

.mcp-step-desc {
  margin: 0 0 14px;
  font-size: 12.5px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.52);
}

.mcp-step-desc em {
  font-style: normal;
  color: rgb(var(--paper-rgb) / 0.75);
}

.mcp-code {
  position: relative;
}

.mcp-code pre {
  margin: 0;
  padding: 18px 18px;
  overflow-x: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 12px;
  line-height: 1.75;
  color: rgb(var(--code-text-rgb));
  background: rgb(var(--code-bg-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}

.mcp-copy {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 5px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.65);
  background: rgb(var(--paper-rgb) / 0.06);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  cursor: pointer;
  transition:
    color 0.2s ease,
    border-color 0.2s ease;
}

.mcp-copy:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}

.mcp-table-wrap {
  overflow-x: auto;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}

.mcp-table {
  width: 100%;
  min-width: 640px;
  border-collapse: collapse;
  font-size: 12px;
}

.mcp-table th {
  padding: 12px 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 10px;
  font-weight: 400;
  letter-spacing: 0.14em;
  text-align: left;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.42);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.03);
}

.mcp-table td {
  padding: 12px 16px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.62);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.07);
  vertical-align: top;
}

.mcp-table tbody tr:last-child td {
  border-bottom: none;
}

.mcp-table tbody tr:hover td {
  background: rgb(var(--paper-rgb) / 0.02);
}

.mcp-table td:first-child code {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
  white-space: nowrap;
}

.mcp-params {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.45) !important;
}

.mcp-options {
  padding: 22px 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}

.mcp-option-head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 10px;
}

.mcp-option-head code {
  font-size: 13px;
}

.mcp-option-head span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', monospace;
  font-size: 10.5px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.42);
}

.mcp-options p {
  margin: 0 0 16px;
  font-size: 12.5px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.52);
}

.mcp-foot {
  padding-top: 32px;
  padding-bottom: 72px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}

.mcp-foot-links {
  display: flex;
  flex-wrap: wrap;
  gap: 14px 32px;
  margin-top: 14px;
}

.mcp-foot-links a {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.68);
  transition: color 0.2s ease;
}

.mcp-foot-links a:hover {
  color: rgb(var(--acid-rgb));
}

@media (max-width: 860px) {
  .mcp-features {
    grid-template-columns: 1fr;
  }

  .mcp-hero {
    padding-top: 48px;
  }
}
</style>
