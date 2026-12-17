<template>
  <div class="agent-page container-nf py-14">
    <header class="agent-head">
      <div>
        <p class="eyebrow">AGENT STUDIO / 智能协作</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Agent<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-2xl text-sm leading-relaxed text-fog">
          写作 Agent 负责选题、资料检索、初稿与润色；整理 Agent 负责标签、摘要、关联内容与合并重复笔记。
          所有改动都会先生成 diff 预览，由你确认后才写入并留下审计记录。
        </p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio' })">← 创作中心</BaseButton>
      </div>
    </header>

    <div v-if="options && !options.aiReady" class="agent-notice">
      <strong>Agent 尚未启用</strong>
      <span>请管理员先在系统配置中完成 AI Chat 模型设置后再使用。</span>
    </div>

    <div class="agent-grid">
      <section class="panel create-panel">
        <div class="panel-head">
          <p class="eyebrow">NEW RUN</p>
          <div class="tabs">
            <button :class="{ active: tab === 'writing' }" @click="switchTab('writing')">写作 Agent</button>
            <button :class="{ active: tab === 'organizing' }" @click="switchTab('organizing')">整理 Agent</button>
          </div>
        </div>

        <template v-if="tab === 'writing'">
          <label class="field">
            <span>写作目标</span>
            <textarea
              v-model="writing.goal"
              rows="4"
              maxlength="2000"
              placeholder="例如：写一篇关于「长期独立写作」的随笔，面向独立开发者，2500 字左右，有明确观点和结构…"
            />
          </label>
          <div class="writing-modes">
            <button
              type="button"
              :class="{ active: writing.sourceMode === 'FREE' }"
              @click="writing.sourceMode = 'FREE'"
            >
              <strong>自由创作</strong>
              <small>Agent 从零写一篇全新文章，不依赖站内内容</small>
            </button>
            <button
              type="button"
              :class="{ active: writing.sourceMode === 'SITE' }"
              @click="writing.sourceMode = 'SITE'"
            >
              <strong>结合站内资料</strong>
              <small>先检索已发布文章与笔记，再生成草稿</small>
            </button>
          </div>
          <div class="field-row">
            <label class="field">
              <span>写作方式</span>
              <select v-model="writing.articleId">
                <option :value="0">从空白开始</option>
                <option v-for="article in writingDrafts" :key="article.id" :value="article.id">
                  润色：{{ article.title }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>文章分类（可选）</span>
              <select v-model="writing.categoryId">
                <option :value="0">交给 Agent 判断</option>
                <option v-for="category in articleCategories" :key="category.id" :value="category.id">
                  {{ category.name }}
                </option>
              </select>
            </label>
          </div>
          <div class="hint">
            {{
              writing.sourceMode === 'FREE'
                ? '自由创作模式只使用通用知识与创意，不检索站内文章，适合写全新选题。'
                : 'Agent 会检索站内已发布内容作为资料；草稿与未公开内容不会进入检索。'
            }}
          </div>
          <BaseButton class="run-btn" :loading="creating" :disabled="!canWrite" @click="startWriting">
            开始写作
          </BaseButton>
        </template>

        <template v-else>
          <div class="org-actions">
            <button
              v-for="item in organizeActions"
              :key="item.value"
              :class="{ active: organizing.action === item.value }"
              :disabled="item.adminOnly && !isAdmin"
              @click="organizing.action = item.value"
            >
              {{ item.label }}
            </button>
          </div>

          <label v-if="organizing.action !== 'MERGE_NOTES' && organizing.action !== 'ORGANIZE_NOTE'" class="field">
            <span>选择文章</span>
            <select v-model="organizing.articleId">
              <option :value="0">请选择文章草稿</option>
              <option v-for="article in organizingDrafts" :key="article.id" :value="article.id">
                {{ article.title }} · {{ article.updateTime || '' }}
              </option>
            </select>
          </label>

          <label v-if="organizing.action === 'ORGANIZE_NOTE'" class="field">
            <span>选择笔记</span>
            <select v-model="organizing.noteId">
              <option :value="0">请选择笔记</option>
              <option v-for="note in options?.notes || []" :key="note.id" :value="note.id">
                {{ note.title }} · {{ note.updateTime || '' }}
              </option>
            </select>
          </label>

          <div v-if="organizing.action === 'MERGE_NOTES'" class="merge-fields">
            <label class="field">
              <span>合并后保留的目标笔记</span>
              <select v-model="organizing.targetNoteId">
                <option :value="0">请选择目标笔记</option>
                <option v-for="note in options?.notes || []" :key="note.id" :value="note.id">
                  {{ note.title }}
                </option>
              </select>
            </label>
            <div class="field">
              <span>需要合并并删除的重复笔记（可选）</span>
              <div class="note-picker">
                <label
                  v-for="note in mergeCandidates"
                  :key="note.id"
                  :class="{ active: organizing.sourceNoteIds.includes(note.id) }"
                >
                  <input
                    type="checkbox"
                    :value="note.id"
                    :checked="organizing.sourceNoteIds.includes(note.id)"
                    @change="toggleSource(note.id)"
                  />
                  <span>{{ note.title }}</span>
                </label>
                <p v-if="mergeCandidates.length === 0" class="empty-inline">没有其他笔记可合并</p>
              </div>
              <small class="field-hint">
                不勾选时，Agent 会检索与目标笔记高度重复的内容，并在预览中列出待删除的源笔记。
              </small>
            </div>
          </div>

          <label class="field">
            <span>整理要求（可选）</span>
            <textarea
              v-model="organizing.goal"
              rows="3"
              maxlength="2000"
              placeholder="例如：生成 160 字摘要，补 3 个标签，把相关文章链接放到正文末尾，不要改动原观点…"
            />
          </label>
          <div class="hint">
            普通作者只能整理自己的草稿；笔记整理与合并仅管理员可用。已发布内容确认后会立即生效。
          </div>
          <BaseButton class="run-btn" :loading="creating" :disabled="!canOrganize" @click="startOrganizing">
            开始整理
          </BaseButton>
        </template>

        <p v-if="error" class="agent-error">{{ error }}</p>
      </section>

      <section class="panel run-panel">
        <div class="panel-head">
          <p class="eyebrow">RUN &amp; PREVIEW</p>
          <span v-if="currentRun" class="status-pill" :class="statusTone(currentRun.status)">
            {{ statusLabel(currentRun.status) }}
          </span>
        </div>

        <div v-if="!currentRun" class="empty-run">
          <p class="eyebrow">NO ACTIVE RUN</p>
          <h2>等待你的第一个 Agent 任务</h2>
          <p>左侧填写目标后开始运行。Agent 会展示检索、读取与生成的每一步，以及最终 diff。</p>
        </div>

        <template v-else>
          <div class="run-meta">
            <div>
              <strong>{{ actionLabel(currentRun.action, currentRun.sourceMode) }}</strong>
              <span>{{ currentRun.summary || 'Agent 正在处理…' }}</span>
            </div>
            <button
              v-if="currentRun.status === 'RUNNING' || currentRun.status === 'PREVIEW'"
              class="cancel-link"
              :disabled="cancelling"
              @click="cancel"
            >
              取消
            </button>
          </div>

          <ol class="steps">
            <li v-for="step in currentRun.steps || []" :key="step.id" :class="{ failed: step.status === 'FAILED' }">
              <span class="step-index">{{ step.seq }}</span>
              <div class="step-body">
                <strong>{{ stepTitle(step) }}</strong>
                <p v-if="stepMessage(step)">{{ stepMessage(step) }}</p>
              </div>
            </li>
          </ol>

          <div v-if="polling" class="polling">
            <span class="pulse" /> Agent 正在检索与思考，通常需要 20–90 秒…
          </div>

          <div v-if="currentRun.error" class="agent-error">{{ currentRun.error }}</div>

          <div v-if="preview" class="preview">
            <div class="preview-head">
              <div>
                <p class="eyebrow">CHANGESET</p>
                <h2>{{ preview.title || '变更预览' }}</h2>
              </div>
              <div class="preview-actions">
                <BaseButton
                  v-if="currentRun.status === 'PREVIEW'"
                  size="sm"
                  :loading="confirming"
                  @click="confirm"
                >
                  确认落库
                </BaseButton>
                <BaseButton
                  v-if="currentRun.status === 'PREVIEW'"
                  variant="ghost"
                  size="sm"
                  @click="cancel"
                >
                  放弃
                </BaseButton>
              </div>
            </div>

            <ul v-if="preview.warnings?.length" class="warnings">
              <li v-for="warning in preview.warnings" :key="warning">{{ warning }}</li>
            </ul>

            <div class="fields">
              <div v-for="(field, index) in preview.fields" :key="`${field.label}-${index}`" class="change-field">
                <div class="field-label">
                  <strong>{{ field.label }}</strong>
                  <span v-if="field.changed === false" class="unchanged">无变化</span>
                </div>

                <div v-if="field.diff?.length" class="diff">
                  <div class="diff-stats">
                    <span class="add">+{{ field.added }}</span>
                    <span class="remove">-{{ field.removed }}</span>
                    <span>{{ field.beforeLength }} → {{ field.afterLength }} 字符</span>
                    <span v-if="field.truncated" class="truncated">仅展示部分内容</span>
                  </div>
                  <div class="diff-lines">
                    <div
                      v-for="(line, lineIndex) in field.diff"
                      :key="lineIndex"
                      class="diff-line"
                      :class="line.type"
                    >
                      <span class="line-mark">{{ line.type === 'add' ? '+' : line.type === 'remove' ? '-' : ' ' }}</span>
                      <span class="line-text">{{ line.text || ' ' }}</span>
                    </div>
                  </div>
                </div>

                <div v-else-if="field.before || field.after" class="field-values">
                  <div v-if="field.before" class="value-box before">
                    <span>原</span>
                    <p>{{ field.before }}</p>
                  </div>
                  <div v-if="field.after" class="value-box after">
                    <span>新</span>
                    <p>{{ field.after }}</p>
                  </div>
                </div>
              </div>
            </div>

            <div v-if="preview.mergeSources?.length" class="merge-list">
              <p class="eyebrow">WILL DELETE</p>
              <ul>
                <li v-for="note in preview.mergeSources" :key="note.id">
                  《{{ note.title }}》<span v-if="note.status === 1">已发布</span>
                </li>
              </ul>
            </div>

            <div v-if="currentRun.result" class="result-card">
              <strong>{{ currentRun.result.message }}</strong>
              <button v-if="currentRun.result.url" class="result-link" @click="openResult">
                查看内容 →
              </button>
            </div>
          </div>
        </template>
      </section>
    </div>

    <section class="history">
      <div class="history-head">
        <p class="eyebrow">HISTORY</p>
        <span>最近 8 次运行</span>
      </div>
      <div v-if="runs.length === 0" class="empty-inline">还没有 Agent 运行记录。</div>
      <button v-for="run in runs" :key="run.id" class="history-row" @click="selectRun(run.id)">
        <span class="status-dot" :class="statusTone(run.status)" />
        <span class="history-main">
          <strong>{{ actionLabel(run.action, run.sourceMode) }}</strong>
          <small>{{ run.goal }}</small>
        </span>
        <span class="history-summary">{{ run.summary || '—' }}</span>
        <span class="history-status">{{ statusLabel(run.status) }}</span>
        <span class="history-time">{{ run.createTime || '' }}</span>
      </button>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import {
  cancelAgentRun,
  confirmAgentRun,
  createAgentRun,
  getAgentOptions,
  getAgentRun,
  pageAgentRuns,
  type AgentAction,
  type AgentOptionsVO,
  type AgentPreview,
  type AgentRunVO,
  type AgentSourceMode,
  type AgentStepVO,
} from '@/api/agent'

type Tab = 'writing' | 'organizing'
type OrganizeAction = 'ORGANIZE_ARTICLE' | 'ORGANIZE_NOTE' | 'MERGE_NOTES'

const router = useRouter()

const options = ref<AgentOptionsVO | null>(null)
const runs = ref<AgentRunVO[]>([])
const currentRun = ref<AgentRunVO | null>(null)
const tab = ref<Tab>('writing')
const error = ref('')
const creating = ref(false)
const confirming = ref(false)
const cancelling = ref(false)
const polling = ref(false)
let pollTimer: number | undefined

const writing = reactive({
  goal: '',
  articleId: 0,
  categoryId: 0,
  sourceMode: 'FREE' as AgentSourceMode,
})

const organizing = reactive({
  action: 'ORGANIZE_ARTICLE' as OrganizeAction,
  articleId: 0,
  noteId: 0,
  targetNoteId: 0,
  sourceNoteIds: [] as number[],
  goal: '',
})

const organizeActions = [
  { value: 'ORGANIZE_ARTICLE' as OrganizeAction, label: '整理文章', adminOnly: false },
  { value: 'ORGANIZE_NOTE' as OrganizeAction, label: '整理笔记', adminOnly: true },
  { value: 'MERGE_NOTES' as OrganizeAction, label: '合并笔记', adminOnly: true },
]

const isAdmin = computed(() => options.value?.noteEnabled === true)
const articleCategories = computed(() =>
  (options.value?.categories ?? []).filter((category) => category.type === 'ARTICLE'),
)
const writingDrafts = computed(() =>
  (options.value?.articles ?? []).filter((article) => article.status === 0 && article.reviewStatus !== 1),
)
const organizingDrafts = computed(() => {
  const articles = options.value?.articles ?? []
  return isAdmin.value
    ? articles.filter((article) => article.reviewStatus !== 1)
    : articles.filter((article) => article.status === 0 && article.reviewStatus !== 1)
})
const mergeCandidates = computed(() =>
  (options.value?.notes ?? []).filter((note) => note.id !== organizing.targetNoteId),
)
const preview = computed<AgentPreview | null>(() => currentRun.value?.preview ?? null)

const canWrite = computed(() => {
  if (!options.value?.aiReady || creating.value) return false
  if (writing.articleId > 0) return true
  return writing.goal.trim().length >= 4
})

const canOrganize = computed(() => {
  if (!options.value?.aiReady || creating.value) return false
  if (organizing.action === 'MERGE_NOTES') return organizing.targetNoteId > 0
  if (organizing.action === 'ORGANIZE_NOTE') return organizing.noteId > 0
  return organizing.articleId > 0
})

onMounted(async () => {
  await Promise.all([loadOptions(), loadRuns()])
})

onUnmounted(stopPolling)

async function loadOptions() {
  try {
    options.value = await getAgentOptions()
  } catch (loadError) {
    error.value = (loadError as Error).message
  }
}

async function loadRuns() {
  try {
    const page = await pageAgentRuns({ page: 1, pageSize: 8 })
    runs.value = page.records
  } catch {
    // 历史记录加载失败不阻塞主流程
  }
}

function switchTab(next: Tab) {
  tab.value = next
  error.value = ''
}

function toggleSource(id: number) {
  const index = organizing.sourceNoteIds.indexOf(id)
  if (index >= 0) {
    organizing.sourceNoteIds.splice(index, 1)
  } else if (organizing.sourceNoteIds.length < 5) {
    organizing.sourceNoteIds.push(id)
  }
}

async function startWriting() {
  if (!canWrite.value) return
  error.value = ''
  creating.value = true
  try {
    const articleId = writing.articleId > 0 ? writing.articleId : null
    const baseGoal = writing.goal.trim() || '润色这篇草稿，保持作者原意，提升结构与表达'
    const goal = writing.categoryId > 0
      ? `${baseGoal}\n指定文章分类 ID：${writing.categoryId}（请用 list_taxonomy 核对后使用该分类）`
      : baseGoal
    const run = await createAgentRun({
      agentType: 'WRITING',
      action: 'WRITE_ARTICLE',
      articleId,
      goal,
      sourceMode: writing.sourceMode,
    })
    currentRun.value = run
    startPolling(run.id)
    await loadRuns()
  } catch (startError) {
    error.value = (startError as Error).message
  } finally {
    creating.value = false
  }
}

async function startOrganizing() {
  if (!canOrganize.value) return
  error.value = ''
  const mergeSources =
    organizing.action === 'MERGE_NOTES'
      ? organizing.sourceNoteIds.filter((id) => id !== organizing.targetNoteId)
      : []
  creating.value = true
  try {
    const payload = {
      agentType: 'ORGANIZING' as const,
      action: organizing.action as AgentAction,
      articleId: organizing.action === 'ORGANIZE_ARTICLE' ? organizing.articleId : null,
      noteId: organizing.action === 'ORGANIZE_NOTE' ? organizing.noteId : null,
      targetNoteId: organizing.action === 'MERGE_NOTES' ? organizing.targetNoteId : null,
      sourceNoteIds: organizing.action === 'MERGE_NOTES' ? mergeSources : undefined,
      goal: organizing.goal.trim() || undefined,
    }
    const run = await createAgentRun(payload)
    currentRun.value = run
    startPolling(run.id)
    await loadRuns()
  } catch (startError) {
    error.value = (startError as Error).message
  } finally {
    creating.value = false
  }
}

function startPolling(id: number) {
  stopPolling()
  polling.value = true
  void poll(id)
  pollTimer = window.setInterval(() => void poll(id), 1600)
}

function stopPolling() {
  if (pollTimer !== undefined) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
  polling.value = false
}

async function poll(id: number) {
  try {
    const run = await getAgentRun(id)
    currentRun.value = run
    if (run.status !== 'RUNNING' && run.status !== 'APPLYING') {
      stopPolling()
      await loadRuns()
    }
  } catch (pollError) {
    stopPolling()
    error.value = (pollError as Error).message
  }
}

async function confirm() {
  if (!currentRun.value || confirming.value) return
  confirming.value = true
  error.value = ''
  try {
    const run = await confirmAgentRun(currentRun.value.id)
    currentRun.value = run
    await Promise.all([loadOptions(), loadRuns()])
  } catch (confirmError) {
    error.value = (confirmError as Error).message
    await poll(currentRun.value.id)
  } finally {
    confirming.value = false
  }
}

async function cancel() {
  if (!currentRun.value || cancelling.value) return
  cancelling.value = true
  try {
    currentRun.value = await cancelAgentRun(currentRun.value.id)
    stopPolling()
    await loadRuns()
  } catch (cancelError) {
    error.value = (cancelError as Error).message
  } finally {
    cancelling.value = false
  }
}

async function selectRun(id: number) {
  error.value = ''
  try {
    const run = await getAgentRun(id)
    currentRun.value = run
    if (run.status === 'RUNNING' || run.status === 'APPLYING') {
      startPolling(run.id)
    } else {
      stopPolling()
    }
  } catch (selectError) {
    error.value = (selectError as Error).message
  }
}

function openResult() {
  const url = currentRun.value?.result?.url
  if (!url) return
  if (url.startsWith('/studio/edit/')) {
    void router.push(url)
  } else {
    window.open(url, '_blank', 'noopener')
  }
}

function actionLabel(action: AgentAction | string, sourceMode?: AgentSourceMode | null) {
  const labels: Record<string, string> = {
    WRITE_ARTICLE: '写作 / 润色',
    ORGANIZE_ARTICLE: '文章整理',
    ORGANIZE_NOTE: '笔记整理',
    MERGE_NOTES: '重复笔记合并',
  }
  const label = labels[action] || action
  if (action === 'WRITE_ARTICLE' && sourceMode === 'FREE') {
    return `${label} · 自由创作`
  }
  return label
}

function statusLabel(status: string) {
  const labels: Record<string, string> = {
    RUNNING: '执行中',
    APPLYING: '落库中',
    PREVIEW: '待确认',
    CONFIRMED: '已落库',
    CANCELLED: '已取消',
    FAILED: '失败',
  }
  return labels[status] || status
}

function statusTone(status: string) {
  return {
    running: status === 'RUNNING' || status === 'APPLYING',
    preview: status === 'PREVIEW',
    confirmed: status === 'CONFIRMED',
    cancelled: status === 'CANCELLED',
    failed: status === 'FAILED',
  }
}

const toolLabels: Record<string, string> = {
  search_site: '检索站内资料',
  get_site_stats: '查询站点统计',
  list_my_drafts: '读取我的草稿',
  get_article: '读取文章',
  get_note: '读取笔记',
  list_notes: '列出笔记',
  list_taxonomy: '读取标签与分类',
  propose_article: '生成文章预览',
  propose_article_update: '生成文章整理预览',
  propose_note_update: '生成笔记整理预览',
  propose_note_merge: '生成合并预览',
}

function stepTitle(step: AgentStepVO) {
  if (step.stepType === 'TOOL' && step.toolName) {
    return toolLabels[step.toolName] || step.toolName
  }
  const labels: Record<string, string> = {
    MESSAGE: '任务状态',
    PREVIEW: '生成变更预览',
    APPLY: '落库',
    ERROR: '执行失败',
  }
  return labels[step.stepType] || step.stepType
}

function stepMessage(step: AgentStepVO) {
  if (step.status === 'FAILED') {
    return step.message || parseError(step.result) || '工具执行失败'
  }
  if (step.message) return step.message
  return parseMessage(step.result)
}

function parseError(raw?: string | null) {
  if (!raw) return ''
  try {
    const data = JSON.parse(raw) as { error?: string }
    return data.error || ''
  } catch {
    return ''
  }
}

function parseMessage(raw?: string | null) {
  if (!raw) return ''
  try {
    const data = JSON.parse(raw) as { message?: string; ok?: boolean }
    return data.message || ''
  } catch {
    return ''
  }
}
</script>

<style scoped>
.agent-head {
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
.agent-notice {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 18px;
  align-items: baseline;
  margin-top: 24px;
  padding: 16px 20px;
  border: 1px solid rgb(var(--ember-rgb) / 0.4);
  background: rgb(var(--ember-rgb) / 0.06);
  font-size: 13px;
}
.agent-notice strong {
  color: rgb(var(--ember-rgb));
}
.agent-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
  gap: 22px;
  margin-top: 30px;
  align-items: start;
}
.panel {
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 24px;
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.tabs {
  display: flex;
  gap: 4px;
}
.tabs button {
  padding: 8px 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px solid transparent;
  transition: all 0.2s;
}
.tabs button:hover {
  color: rgb(var(--paper-rgb));
}
.tabs button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.07);
}
.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;
}
.field > span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.42);
}
.field textarea,
.field select {
  width: 100%;
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb));
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  outline: none;
  transition: border-color 0.2s;
  resize: vertical;
}
.field textarea:focus,
.field select:focus {
  border-color: rgb(var(--acid-rgb) / 0.55);
}
.field-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}
.hint {
  padding: 12px 14px;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.42);
  border-left: 2px solid rgb(var(--acid-rgb) / 0.4);
}
.field-hint {
  display: block;
  margin-top: 6px;
  font-size: 10px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.38);
}
.writing-modes {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 16px;
}
.writing-modes button {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 12px 14px;
  text-align: left;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: all 0.2s;
}
.writing-modes button:hover {
  border-color: rgb(var(--paper-rgb) / 0.3);
}
.writing-modes button.active {
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.06);
}
.writing-modes strong {
  font-size: 12px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.75);
}
.writing-modes button.active strong {
  color: rgb(var(--acid-rgb));
}
.writing-modes small {
  font-size: 10px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.38);
}
.run-btn {
  width: 100%;
  margin-top: 18px;
}
.org-actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-bottom: 18px;
}
.org-actions button {
  padding: 10px 8px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.55);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: all 0.2s;
}
.org-actions button:hover:not(:disabled) {
  color: rgb(var(--paper-rgb));
}
.org-actions button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.06);
}
.org-actions button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.merge-fields {
  padding: 14px;
  border: 1px dashed rgb(var(--paper-rgb) / 0.18);
  margin-bottom: 16px;
}
.note-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  max-height: 150px;
  overflow: auto;
}
.note-picker label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.55);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  cursor: pointer;
}
.note-picker label.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.05);
}
.note-picker input {
  display: none;
}
.agent-error {
  margin-top: 16px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--ember-rgb));
  border: 1px solid rgb(var(--ember-rgb) / 0.35);
  background: rgb(var(--ember-rgb) / 0.05);
}
.run-panel {
  min-height: 440px;
}
.empty-run {
  padding: 70px 20px;
  text-align: center;
}
.empty-run h2 {
  margin: 14px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
}
.empty-run p:last-child {
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.42);
  max-width: 340px;
  margin: 0 auto;
  line-height: 1.7;
}
.run-meta {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.run-meta strong {
  display: block;
  font-size: 15px;
}
.run-meta span {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.cancel-link {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.4);
  text-decoration: underline;
}
.cancel-link:hover {
  color: rgb(var(--ember-rgb));
}
.steps {
  list-style: none;
  margin: 16px 0 0;
  padding: 0;
  max-height: 210px;
  overflow: auto;
}
.steps li {
  display: flex;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.06);
}
.step-index {
  width: 22px;
  height: 22px;
  flex: none;
  display: grid;
  place-items: center;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
}
.steps li.failed .step-index {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.5);
}
.step-body strong {
  display: block;
  font-size: 12px;
  font-weight: 500;
}
.step-body p {
  margin: 2px 0 0;
  font-size: 10px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.42);
}
.polling {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.pulse {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: rgb(var(--acid-rgb));
  animation: pulse 1.2s infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 0.25; transform: scale(0.85); }
  50% { opacity: 1; transform: scale(1.15); }
}
.preview {
  margin-top: 20px;
}
.preview-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}
.preview-head h2 {
  margin: 8px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  line-height: 1.35;
}
.preview-actions {
  display: flex;
  gap: 8px;
  flex: none;
}
.warnings {
  list-style: none;
  margin: 0 0 14px;
  padding: 10px 14px;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--ember-rgb));
  border: 1px solid rgb(var(--ember-rgb) / 0.3);
  background: rgb(var(--ember-rgb) / 0.04);
}
.fields {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.change-field {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  padding-top: 12px;
}
.field-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}
.field-label strong {
  font-size: 12px;
}
.unchanged {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.field-values {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.value-box {
  padding: 8px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
}
.value-box > span {
  font-family: 'JetBrains Mono', monospace;
  font-size: 8px;
  letter-spacing: 0.15em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.value-box.before p {
  color: rgb(var(--paper-rgb) / 0.5);
  text-decoration: line-through;
  text-decoration-color: rgb(var(--ember-rgb) / 0.5);
}
.value-box p {
  margin: 4px 0 0;
  font-size: 11px;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}
.diff {
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.diff-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  padding: 8px 12px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.4);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.diff-stats .add {
  color: rgb(var(--acid-rgb));
}
.diff-stats .remove {
  color: rgb(var(--ember-rgb));
}
.diff-stats .truncated {
  color: rgb(var(--ember-rgb));
}
.diff-lines {
  max-height: 320px;
  overflow: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  line-height: 1.7;
}
.diff-line {
  display: flex;
  gap: 8px;
  padding: 0 10px;
  white-space: pre-wrap;
  word-break: break-word;
}
.diff-line.add {
  background: rgb(var(--acid-rgb) / 0.08);
  color: rgb(var(--acid-rgb));
}
.diff-line.remove {
  background: rgb(var(--ember-rgb) / 0.08);
  color: rgb(var(--ember-rgb));
}
.diff-line.equal {
  color: rgb(var(--paper-rgb) / 0.42);
}
.line-mark {
  flex: none;
  width: 10px;
  opacity: 0.7;
}
.line-text {
  white-space: pre-wrap;
  word-break: break-word;
}
.merge-list {
  margin-top: 16px;
  padding: 12px 14px;
  border: 1px solid rgb(var(--ember-rgb) / 0.35);
  background: rgb(var(--ember-rgb) / 0.04);
}
.merge-list ul {
  margin: 8px 0 0;
  padding-left: 18px;
  font-size: 12px;
  line-height: 1.8;
}
.merge-list li span {
  margin-left: 8px;
  font-size: 9px;
  color: rgb(var(--ember-rgb));
}
.result-card {
  margin-top: 18px;
  padding: 14px 16px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.05);
  font-size: 12px;
}
.result-link {
  font-size: 12px;
  color: rgb(var(--acid-rgb));
}
.status-pill {
  padding: 5px 10px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  border: 1px solid;
}
.status-pill.running {
  color: #8fb4ff;
  border-color: #8fb4ff66;
}
.status-pill.preview {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.45);
}
.status-pill.confirmed {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.status-pill.cancelled {
  color: rgb(var(--paper-rgb) / 0.4);
  border-color: rgb(var(--paper-rgb) / 0.2);
}
.status-pill.failed {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.45);
}
.history {
  margin-top: 34px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.12);
  padding-top: 22px;
}
.history-head {
  display: flex;
  align-items: baseline;
  gap: 14px;
  margin-bottom: 12px;
}
.history-head span {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.history-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 6px;
  text-align: left;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.07);
  cursor: pointer;
  transition: background 0.2s;
}
.history-row:hover {
  background: rgb(var(--paper-rgb) / 0.03);
}
.status-dot {
  width: 7px;
  height: 7px;
  flex: none;
  border-radius: 50%;
  background: rgb(var(--paper-rgb) / 0.3);
}
.status-dot.running {
  background: #8fb4ff;
  animation: pulse 1.4s infinite;
}
.status-dot.preview {
  background: rgb(var(--ember-rgb));
}
.status-dot.confirmed {
  background: rgb(var(--acid-rgb));
}
.status-dot.failed {
  background: rgb(var(--ember-rgb));
}
.history-main {
  min-width: 0;
  flex: 1.2;
}
.history-main strong {
  display: block;
  font-size: 12px;
  font-weight: 500;
}
.history-main small {
  display: block;
  margin-top: 2px;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.38);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.history-summary {
  flex: 1;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.42);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.history-status {
  width: 54px;
  flex: none;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.history-time {
  width: 140px;
  flex: none;
  text-align: right;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.32);
}
.empty-inline {
  padding: 14px 0;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.35);
}
@media (max-width: 960px) {
  .agent-grid {
    grid-template-columns: 1fr;
  }
  .field-row {
    grid-template-columns: 1fr;
  }
  .history-summary,
  .history-time {
    display: none;
  }
}
</style>
