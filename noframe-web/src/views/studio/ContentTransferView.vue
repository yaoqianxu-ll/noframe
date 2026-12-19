<template>
  <div class="transfer-page container-nf py-14">
    <header class="transfer-head">
      <div>
        <p class="eyebrow">CONTENT TRANSFER / 内容迁移</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Transfer<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-xl text-sm leading-relaxed text-fog">数据能带走，才敢长期写</p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio' })">← 创作中心</BaseButton>
      </div>
    </header>

    <div class="transfer-grid">
      <!-- 导出 -->
      <section class="panel">
        <div class="panel-head">
          <p class="eyebrow">EXPORT / 导出</p>
          <span class="panel-mark">↓</span>
        </div>
        <h2 class="panel-title">把内容打包带走</h2>
        <p class="panel-desc">
          导出为 Markdown 文件 + YAML frontmatter，附带一份 <code>README.md</code> 清单。
          普通用户导出自己创作的全部文章；管理员导出全站文章与全部笔记。
        </p>

        <ul class="feature-list">
          <li>
            <span class="dot" />
            <span>Markdown 正文，元数据写入 YAML frontmatter，便于被其他工具识别。</span>
          </li>
          <li>
            <span class="dot" />
            <span>文章与笔记分目录存放，压缩为单个 ZIP 一次性下载。</span>
          </li>
        </ul>

        <div class="structure">
          <p class="structure-label">ZIP 结构示意</p>
          <pre class="structure-tree">noframe-export-yyyyMMdd-HHmm.zip
├─ README.md
├─ articles/
│   └─ *.md
└─ notes/
    └─ *.md</pre>
        </div>

        <BaseButton class="action-btn" :loading="exporting" :disabled="exporting" @click="handleExport">
          {{ exporting ? '打包中…' : '导出全部内容（ZIP）' }}
        </BaseButton>
        <p v-if="exportMessage" class="feedback" :class="{ error: exportError }">{{ exportMessage }}</p>
      </section>

      <!-- 导入 -->
      <section class="panel">
        <div class="panel-head">
          <p class="eyebrow">IMPORT / 导入</p>
          <span class="panel-mark">↑</span>
        </div>
        <h2 class="panel-title">从 Obsidian 迁移</h2>
        <p class="panel-desc">
          上传 Obsidian 仓库导出的 ZIP，自动解析 <code>.md</code> 并读取 frontmatter 的
          title / tags / date，创建为草稿（不会直接发布，需审核通过后才上线）。
          会自动跳过 <code>.obsidian/</code>、隐藏目录与附件文件。
        </p>

        <div class="limits">
          <span>ZIP ≤ 20MB</span>
          <span>单文件 ≤ 2MB</span>
          <span>最多 500 篇</span>
        </div>

        <input
          ref="fileInput"
          type="file"
          accept=".zip,application/zip"
          class="hidden-input"
          @change="onFileChange"
        />

        <div
          class="dropzone"
          :class="{ dragging, filled: !!selectedFile, disabled: importing }"
          @click="pickFile"
          @dragover.prevent="onDragOver"
          @dragleave.prevent="dragging = false"
          @drop.prevent="onDrop"
        >
          <template v-if="!selectedFile">
            <span class="dz-icon">⤒</span>
            <strong>拖拽 .zip 到此处，或点击选择文件</strong>
            <small>支持 Obsidian 仓库导出的 ZIP 压缩包</small>
          </template>
          <template v-else>
            <span class="file-badge">ZIP</span>
            <div class="file-meta">
              <span class="file-name" :title="selectedFile.name">{{ selectedFile.name }}</span>
              <span class="file-size">{{ formatSize(selectedFile.size) }}</span>
            </div>
            <button type="button" class="file-remove" :disabled="importing" @click.stop="clearFile">移除</button>
          </template>
        </div>

        <div class="target">
          <p class="field-label">导入目标</p>
          <div class="target-options">
            <button
              type="button"
              :class="{ active: target === 'ARTICLE' }"
              :disabled="importing"
              @click="target = 'ARTICLE'"
            >
              文章草稿
            </button>
            <button
              v-if="isAdmin"
              type="button"
              :class="{ active: target === 'NOTE' }"
              :disabled="importing"
              @click="target = 'NOTE'"
            >
              笔记
            </button>
          </div>
        </div>

        <BaseButton class="action-btn" :loading="importing" :disabled="!canImport" @click="handleImport">
          {{ importing ? '导入中…' : '开始导入' }}
        </BaseButton>
        <p v-if="importError" class="feedback error">{{ importError }}</p>

        <div v-if="importResult" class="result">
          <div class="result-head">
            <p class="eyebrow">IMPORT RESULT</p>
            <span class="result-badge">已完成</span>
          </div>
          <div class="result-stats">
            <div class="stat">
              <strong>{{ importResult.total }}</strong>
              <small>总数</small>
            </div>
            <div class="stat ok">
              <strong>{{ importResult.imported }}</strong>
              <small>成功</small>
            </div>
            <div class="stat">
              <strong>{{ importResult.skipped }}</strong>
              <small>跳过</small>
            </div>
            <div class="stat fail">
              <strong>{{ importResult.failed }}</strong>
              <small>失败</small>
            </div>
            <div class="stat">
              <strong>{{ importResult.skippedAttachments }}</strong>
              <small>未导入附件</small>
            </div>
          </div>

          <div v-if="importResult.messages && importResult.messages.length" class="messages">
            <p class="messages-label">处理记录（{{ importResult.messages.length }}）</p>
            <ul class="messages-list">
              <li v-for="(message, index) in importResult.messages" :key="index">{{ message }}</li>
            </ul>
          </div>

          <p class="result-tip">
            导入完成，去
            <button type="button" class="inline-link" @click="router.push({ name: 'studio' })">创作中心</button>
            查看草稿。
          </p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'
import {
  exportContent,
  importObsidian,
  saveContentExport,
  type ContentTransferTarget,
  type ImportResultVO,
} from '@/api/contentTransfer'

const router = useRouter()
const auth = useAuthStore()

const isAdmin = computed(() => auth.isAdmin)

/* ---------- 导出 ---------- */
const exporting = ref(false)
const exportMessage = ref('')
const exportError = ref(false)

async function handleExport() {
  if (exporting.value) return
  exportMessage.value = ''
  exportError.value = false
  exporting.value = true
  try {
    const { blob, fileName } = await exportContent()
    saveContentExport(blob, fileName)
    exportMessage.value = `已开始下载 ${fileName}`
  } catch (error) {
    exportMessage.value = (error as Error).message || '导出失败'
    exportError.value = true
  } finally {
    exporting.value = false
  }
}

/* ---------- 导入 ---------- */
const MAX_ZIP_SIZE = 20 * 1024 * 1024

const fileInput = ref<HTMLInputElement | null>(null)
const selectedFile = ref<File | null>(null)
const dragging = ref(false)
const target = ref<ContentTransferTarget>('ARTICLE')
const importing = ref(false)
const importError = ref('')
const importResult = ref<ImportResultVO | null>(null)

const canImport = computed(() => !!selectedFile.value && !importing.value)

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

function pickFile() {
  if (importing.value) return
  fileInput.value?.click()
}

function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) setFile(file)
  // 重置以便再次选择同一个文件
  input.value = ''
}

function onDragOver() {
  if (importing.value) return
  dragging.value = true
}

function onDrop(event: DragEvent) {
  dragging.value = false
  if (importing.value) return
  const file = event.dataTransfer?.files?.[0]
  if (file) setFile(file)
}

function setFile(file: File) {
  importError.value = ''
  importResult.value = null
  if (!file.name.toLowerCase().endsWith('.zip')) {
    importError.value = '请选择 .zip 压缩包'
    return
  }
  if (file.size > MAX_ZIP_SIZE) {
    importError.value = `ZIP 不能超过 20MB（当前 ${formatSize(file.size)}）`
    return
  }
  selectedFile.value = file
}

function clearFile() {
  if (importing.value) return
  selectedFile.value = null
  importError.value = ''
}

async function handleImport() {
  if (!selectedFile.value || importing.value) return
  importError.value = ''
  importResult.value = null
  importing.value = true
  try {
    importResult.value = await importObsidian(selectedFile.value, target.value)
  } catch (error) {
    importError.value = (error as Error).message || '导入失败'
  } finally {
    importing.value = false
  }
}
</script>

<style scoped>
.transfer-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 32px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.head-actions {
  display: flex;
  gap: 12px;
}
.transfer-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 22px;
  margin-top: 32px;
  align-items: start;
}
.panel {
  display: flex;
  flex-direction: column;
  padding: 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.panel-mark {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 18px;
  line-height: 1;
  color: rgb(var(--acid-rgb));
}
.panel-title {
  margin: 14px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.panel-desc {
  margin: 12px 0 0;
  font-size: 12.5px;
  line-height: 1.85;
  color: rgb(var(--paper-rgb) / 0.55);
}
.panel-desc code,
.structure-label code {
  padding: 1px 5px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
  background: rgb(var(--paper-rgb) / 0.06);
}
.feature-list {
  list-style: none;
  margin: 18px 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.feature-list li {
  display: flex;
  gap: 10px;
  font-size: 11.5px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.45);
}
.feature-list .dot {
  flex: none;
  width: 5px;
  height: 5px;
  margin-top: 8px;
  border-radius: 50%;
  background: rgb(var(--acid-rgb));
}
.structure {
  margin-top: 20px;
  padding: 16px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.025);
}
.structure-label {
  margin: 0 0 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.38);
}
.structure-tree {
  margin: 0;
  overflow-x: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  line-height: 1.9;
  color: rgb(var(--paper-rgb) / 0.55);
  white-space: pre;
}
.action-btn {
  width: 100%;
  margin-top: 22px;
}
.limits {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}
.limits span {
  padding: 4px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.5);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
}
.hidden-input {
  display: none;
}
.dropzone {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 148px;
  margin-top: 16px;
  padding: 22px 18px;
  text-align: center;
  border: 1px dashed rgb(var(--paper-rgb) / 0.22);
  background: rgb(var(--paper-rgb) / 0.015);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}
.dropzone:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.03);
}
.dropzone.dragging {
  border-color: rgb(var(--acid-rgb) / 0.7);
  background: rgb(var(--acid-rgb) / 0.06);
}
.dropzone.filled {
  flex-direction: row;
  justify-content: flex-start;
  text-align: left;
  min-height: 0;
  cursor: default;
}
.dropzone.disabled {
  opacity: 0.6;
  pointer-events: none;
}
.dz-icon {
  font-size: 26px;
  line-height: 1;
  color: rgb(var(--acid-rgb));
}
.dropzone strong {
  font-size: 13px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.8);
}
.dropzone small {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.file-badge {
  flex: none;
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
}
.file-meta {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 500;
  color: rgb(var(--paper-rgb) / 0.85);
}
.file-size {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.file-remove {
  flex: none;
  padding: 6px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.5);
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  transition: color 0.2s, border-color 0.2s;
}
.file-remove:hover:not(:disabled) {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.5);
}
.file-remove:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.target {
  margin-top: 18px;
}
.field-label {
  margin: 0 0 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.42);
}
.target-options {
  display: flex;
  gap: 8px;
}
.target-options button {
  padding: 9px 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.5);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  transition: all 0.2s;
}
.target-options button:hover:not(:disabled) {
  color: rgb(var(--paper-rgb));
  border-color: rgb(var(--paper-rgb) / 0.32);
}
.target-options button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.06);
}
.target-options button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.feedback {
  margin: 14px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--acid-rgb));
}
.feedback.error {
  color: rgb(var(--ember-rgb));
}
.result {
  margin-top: 20px;
  padding: 18px;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.04);
}
.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.result-badge {
  padding: 3px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.45);
}
.result-stats {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 1px;
  margin-top: 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.1);
}
.result-stats .stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 10px;
  background: rgb(var(--paper-rgb) / 0.02);
}
.result-stats strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1;
  color: rgb(var(--paper-rgb) / 0.85);
}
.result-stats small {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.result-stats .ok strong {
  color: rgb(var(--acid-rgb));
}
.result-stats .fail strong {
  color: rgb(var(--ember-rgb));
}
.messages {
  margin-top: 16px;
}
.messages-label {
  margin: 0 0 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.15em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.4);
}
.messages-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 180px;
  overflow-y: auto;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
}
.messages-list li {
  padding: 8px 12px;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.55);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.06);
  word-break: break-word;
}
.messages-list li:last-child {
  border-bottom: 0;
}
.result-tip {
  margin: 14px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
}
.inline-link {
  color: rgb(var(--acid-rgb));
  text-decoration: underline;
  text-underline-offset: 2px;
}
.inline-link:hover {
  color: rgb(var(--paper-rgb));
}
@media (max-width: 900px) {
  .transfer-grid {
    grid-template-columns: 1fr;
  }
  .result-stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 520px) {
  .head-actions {
    width: 100%;
  }
  .head-actions :deep(button) {
    width: 100%;
  }
  .dropzone.filled {
    flex-wrap: wrap;
  }
  .result-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
