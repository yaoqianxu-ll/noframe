<template>
  <div class="tools-page container-nf py-14">
    <header class="tools-head">
      <div>
        <p class="eyebrow">TOOLKIT / 访客小工具</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Tools<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-2xl text-sm leading-relaxed text-fog">
          编码、颜色与 Markdown 的即时工具。全部在浏览器本地完成，不上传内容，不依赖后端。
        </p>
      </div>
      <RouterLink to="/lab" class="lab-link">← 返回实验室</RouterLink>
    </header>

    <p v-if="toast" class="tool-toast">{{ toast }}</p>

    <div class="tools-grid">
      <section class="tool-card">
        <header>
          <p class="eyebrow">ENCODING</p>
          <h2>Base64</h2>
          <p>UTF-8 安全的 Base64 编码 / 解码。</p>
        </header>
        <textarea v-model="base64.input" rows="5" placeholder="输入文本或 Base64…" />
        <div class="tool-actions">
          <button type="button" @click="base64Encode">编码</button>
          <button type="button" @click="base64Decode">解码</button>
          <button type="button" class="ghost" @click="copy(base64.output, 'Base64 结果已复制')">复制结果</button>
        </div>
        <p v-if="base64.error" class="tool-error">{{ base64.error }}</p>
        <output class="tool-output">{{ base64.output || '结果会显示在这里' }}</output>
      </section>

      <section class="tool-card">
        <header>
          <p class="eyebrow">ENCODING</p>
          <h2>URL 编码</h2>
          <p>encodeURIComponent / decodeURIComponent，适合查询参数与路径片段。</p>
        </header>
        <textarea v-model="urlTool.input" rows="5" placeholder="输入文本或 %E4%B8%AD%E6%96%87…" />
        <div class="tool-actions">
          <button type="button" @click="urlEncode">编码</button>
          <button type="button" @click="urlDecode">解码</button>
          <button type="button" class="ghost" @click="copy(urlTool.output, 'URL 结果已复制')">复制结果</button>
        </div>
        <p v-if="urlTool.error" class="tool-error">{{ urlTool.error }}</p>
        <output class="tool-output">{{ urlTool.output || '结果会显示在这里' }}</output>
      </section>

      <section class="tool-card">
        <header>
          <p class="eyebrow">DATA</p>
          <h2>JSON</h2>
          <p>格式化、压缩与语法校验；解析失败会给出错误信息。</p>
        </header>
        <textarea v-model="jsonTool.input" rows="8" placeholder='{"hello":"world"}' />
        <div class="tool-actions">
          <button type="button" @click="formatJson">格式化</button>
          <button type="button" @click="minifyJson">压缩</button>
          <button type="button" class="ghost" @click="copy(jsonTool.output, 'JSON 结果已复制')">复制结果</button>
        </div>
        <p v-if="jsonTool.error" class="tool-error">{{ jsonTool.error }}</p>
        <output class="tool-output code">{{ jsonTool.output || '结果会显示在这里' }}</output>
      </section>

      <section class="tool-card">
        <header>
          <p class="eyebrow">COLOR</p>
          <h2>颜色转换</h2>
          <p>HEX、RGB 与 HSL 互转，支持原生取色器。</p>
        </header>
        <div class="color-preview" :style="{ background: color.hex }" />
        <div class="color-controls">
          <input v-model="color.picker" type="color" aria-label="选择颜色" @input="syncColorFromPicker" />
          <input v-model="color.hex" type="text" placeholder="#c8ff2e" @change="syncColorFromHex" />
        </div>
        <div class="color-values">
          <div v-for="row in colorRows" :key="row.label">
            <span>{{ row.label }}</span>
            <code>{{ row.value }}</code>
            <button type="button" @click="copy(row.value, `${row.label} 已复制`)">复制</button>
          </div>
        </div>
      </section>

      <section class="tool-card wide">
        <header>
          <p class="eyebrow">MARKDOWN</p>
          <h2>Markdown 预览</h2>
          <p>使用站点同款渲染器，支持 KaTeX、Mermaid 与代码高亮；不会上传内容。</p>
        </header>
        <div class="md-split">
          <textarea v-model="markdownSource" rows="14" placeholder="# 标题&#10;&#10;输入 Markdown…" />
          <div class="md-preview prose-noframe" v-html="markdownHtml" @click="handlePreviewClick" />
        </div>
        <div class="tool-actions">
          <button type="button" class="ghost" @click="copy(markdownHtml, 'HTML 已复制')">复制 HTML</button>
          <span class="tool-count">{{ markdownSource.length }} 字符</span>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { useMarkdown } from '@/composables/useMarkdown'
import { useSeo } from '@/composables/useSeo'
import { renderMermaidBlocks } from '@/utils/mermaid'

useSeo(() => ({
  title: 'Tools · 访客小工具',
  description: 'Base64、URL 编码、JSON、颜色转换与 Markdown 预览等浏览器本地工具。',
  keywords: '在线工具,Base64,URL编码,JSON格式化,颜色转换,Markdown预览',
  canonical: '/tools',
}))

const toast = ref('')
let toastTimer: number | undefined

function notify(message: string) {
  toast.value = message
  window.clearTimeout(toastTimer)
  toastTimer = window.setTimeout(() => {
    toast.value = ''
  }, 1800)
}

async function copy(value: string, message: string) {
  if (!value) return
  try {
    await navigator.clipboard.writeText(value)
    notify(message)
  } catch {
    notify('复制失败，请手动选择文本')
  }
}

/* ---------------- Base64 ---------------- */

const base64 = reactive({ input: '', output: '', error: '' })

function bytesToBase64(bytes: Uint8Array) {
  let binary = ''
  for (const byte of bytes) {
    binary += String.fromCharCode(byte)
  }
  return btoa(binary)
}

function base64ToBytes(value: string) {
  const binary = atob(value.replace(/\s+/g, ''))
  const bytes = new Uint8Array(binary.length)
  for (let index = 0; index < binary.length; index++) {
    bytes[index] = binary.charCodeAt(index)
  }
  return bytes
}

function base64Encode() {
  base64.error = ''
  try {
    base64.output = bytesToBase64(new TextEncoder().encode(base64.input))
  } catch (error) {
    base64.error = (error as Error).message
  }
}

function base64Decode() {
  base64.error = ''
  try {
    base64.output = new TextDecoder().decode(base64ToBytes(base64.input.trim()))
  } catch {
    base64.error = '不是合法的 Base64 内容'
  }
}

/* ---------------- URL ---------------- */

const urlTool = reactive({ input: '', output: '', error: '' })

function urlEncode() {
  urlTool.error = ''
  try {
    urlTool.output = encodeURIComponent(urlTool.input)
  } catch (error) {
    urlTool.error = (error as Error).message
  }
}

function urlDecode() {
  urlTool.error = ''
  try {
    urlTool.output = decodeURIComponent(urlTool.input)
  } catch {
    urlTool.error = '存在非法的百分号编码'
  }
}

/* ---------------- JSON ---------------- */

const jsonTool = reactive({ input: '', output: '', error: '' })

function parseJson(): unknown | null {
  jsonTool.error = ''
  try {
    return JSON.parse(jsonTool.input)
  } catch (error) {
    jsonTool.error = (error as Error).message
    return null
  }
}

function formatJson() {
  const value = parseJson()
  if (value !== null) {
    jsonTool.output = JSON.stringify(value, null, 2)
  }
}

function minifyJson() {
  const value = parseJson()
  if (value !== null) {
    jsonTool.output = JSON.stringify(value)
  }
}

/* ---------------- Color ---------------- */

type Rgb = { r: number; g: number; b: number }

function normalizeHex(value: string): string {
  let hex = value.trim().replace(/^#/, '')
  if (/^[0-9a-fA-F]{3}$/.test(hex)) {
    hex = hex.split('').map((char) => char + char).join('')
  }
  return /^[0-9a-fA-F]{6}$/.test(hex) ? `#${hex.toLowerCase()}` : '#c8ff2e'
}

function hexToRgb(hex: string): Rgb {
  return {
    r: parseInt(hex.slice(1, 3), 16),
    g: parseInt(hex.slice(3, 5), 16),
    b: parseInt(hex.slice(5, 7), 16),
  }
}

function rgbToHex({ r, g, b }: Rgb) {
  return `#${[r, g, b].map((value) => Math.round(value).toString(16).padStart(2, '0')).join('')}`
}

function rgbToHsl({ r, g, b }: Rgb) {
  const red = r / 255
  const green = g / 255
  const blue = b / 255
  const max = Math.max(red, green, blue)
  const min = Math.min(red, green, blue)
  const delta = max - min
  let h = 0
  if (delta !== 0) {
    if (max === red) h = ((green - blue) / delta) % 6
    else if (max === green) h = (blue - red) / delta + 2
    else h = (red - green) / delta + 4
    h *= 60
    if (h < 0) h += 360
  }
  const l = (max + min) / 2
  const s = delta === 0 ? 0 : delta / (1 - Math.abs(2 * l - 1))
  return `hsl(${Math.round(h)}, ${Math.round(s * 100)}%, ${Math.round(l * 100)}%)`
}

const color = reactive({ picker: '#c8ff2e', hex: '#c8ff2e' })

function syncColorFromPicker() {
  color.hex = color.picker
}

function syncColorFromHex() {
  color.hex = normalizeHex(color.hex)
  color.picker = color.hex
}

const colorRows = computed(() => {
  const rgb = hexToRgb(color.hex)
  return [
    { label: 'HEX', value: color.hex },
    { label: 'RGB', value: `rgb(${rgb.r}, ${rgb.g}, ${rgb.b})` },
    { label: 'HSL', value: rgbToHsl(rgb) },
  ]
})

/* ---------------- Markdown ---------------- */

const markdownSource = ref('# 标题\n\n在左侧输入 Markdown，右侧实时预览。\n\n- 支持表格、代码块与 KaTeX\n- 内容只在浏览器本地处理\n')
const markdownRef = computed(() => markdownSource.value)
const { html: markdownHtml } = useMarkdown(markdownRef)

watch(markdownHtml, async () => {
  await nextTick()
  await renderMermaidBlocks(document.querySelector<HTMLElement>('.md-preview'))
}, { flush: 'post' })

async function handlePreviewClick(event: MouseEvent) {
  const button = (event.target as HTMLElement | null)?.closest<HTMLButtonElement>('.code-copy')
  if (!button) return
  const code = button.closest('.code-block')?.querySelector('pre code')?.textContent ?? ''
  try {
    await navigator.clipboard.writeText(code)
    button.textContent = '已复制'
    window.setTimeout(() => {
      if (button.isConnected) button.textContent = '复制'
    }, 1400)
  } catch {
    button.textContent = '复制失败'
  }
}
</script>

<style scoped>
.tools-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 32px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.lab-link {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.lab-link:hover {
  color: rgb(var(--acid-rgb));
}
.tool-toast {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 60;
  margin: 0;
  padding: 10px 16px;
  font-size: 11px;
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  box-shadow: 0 10px 30px rgb(0 0 0 / 0.3);
}
.tools-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  margin-top: 28px;
}
.tool-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.tool-card.wide {
  grid-column: 1 / -1;
}
.tool-card header h2 {
  margin: 6px 0 4px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
}
.tool-card header p:last-child {
  margin: 0;
  font-size: 11px;
  line-height: 1.65;
  color: rgb(var(--paper-rgb) / 0.42);
}
.tool-card textarea,
.tool-card input[type='text'] {
  width: 100%;
  padding: 10px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb));
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  outline: none;
  resize: vertical;
}
.tool-card textarea:focus,
.tool-card input[type='text']:focus {
  border-color: rgb(var(--acid-rgb) / 0.55);
}
.tool-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.tool-actions button,
.color-values button {
  padding: 7px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb));
}
.tool-actions button.ghost {
  color: rgb(var(--paper-rgb) / 0.55);
  background: transparent;
  border-color: rgb(var(--paper-rgb) / 0.18);
}
.tool-actions button:hover,
.color-values button:hover {
  opacity: 0.85;
}
.tool-error {
  margin: 0;
  font-size: 11px;
  color: rgb(var(--ember-rgb));
}
.tool-output {
  display: block;
  min-height: 68px;
  max-height: 220px;
  overflow: auto;
  padding: 10px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.65);
  white-space: pre-wrap;
  word-break: break-all;
  background: #0d0d0f;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.tool-output.code {
  color: #8fb4ff;
}
.color-preview {
  height: 84px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
}
.color-controls {
  display: flex;
  gap: 10px;
}
.color-controls input[type='color'] {
  width: 46px;
  height: 38px;
  padding: 2px;
  background: transparent;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
}
.color-controls input[type='text'] {
  flex: 1;
}
.color-values {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.color-values > div {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.color-values span {
  width: 44px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.color-values code {
  flex: 1;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.7);
}
.color-values button {
  padding: 4px 8px;
  font-size: 8px;
}
.md-split {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.md-preview {
  max-height: 380px;
  overflow: auto;
  padding: 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: #0d0d0f;
}
.tool-count {
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.35);
}
@media (max-width: 860px) {
  .tools-grid {
    grid-template-columns: 1fr;
  }
  .md-split {
    grid-template-columns: 1fr;
  }
}
</style>
