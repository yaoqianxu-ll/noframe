<template>
  <section class="memory-panel" aria-label="长期记忆">
    <header class="memory-head">
      <div>
        <span class="memory-eyebrow">LONG-TERM MEMORY</span>
        <h2>长期记忆</h2>
        <p>记住偏好与约定，后续每次对话都会参考；你随时可以查看、修改、停用或删除。</p>
      </div>
      <span v-if="isLoggedIn" class="memory-count">{{ enabledCount }} / {{ store.memories.length }} 启用</span>
    </header>

    <div v-if="!isLoggedIn" class="memory-login">
      <strong>登录后开启跨会话记忆</strong>
      <p>记忆与云端的对话历史会绑定到你的账号，仅你自己可见。</p>
      <button type="button" @click="goLogin">去登录</button>
    </div>

    <template v-else>
      <div class="memory-tip">
        <span aria-hidden="true">记忆指令</span>
        <p>在对话里说「请记住：我喜欢先看结论」或「以后请用更短的段落回答」，会自动存入这里。</p>
      </div>

      <div v-if="!store.memoryEnabled" class="memory-disabled-notice" role="status">
        管理员暂时关闭了长期记忆的自动写入与上下文注入，现有关闭的记忆仍可删除。
      </div>

      <form class="memory-add" @submit.prevent="addMemory">
        <select v-model="newCategory" aria-label="新记忆类型" :disabled="!store.memoryEnabled || adding">
          <option value="PREFERENCE">偏好</option>
          <option value="AGREEMENT">约定</option>
          <option value="FACT">事实</option>
        </select>
        <textarea
          v-model="newContent"
          rows="2"
          maxlength="500"
          placeholder="例如：回答时先给结论，再补充不超过三点的依据"
          :disabled="!store.memoryEnabled || adding"
        />
        <button type="submit" :disabled="!store.memoryEnabled || adding || !newContent.trim()">
          {{ adding ? '保存中…' : '添加记忆' }}
        </button>
      </form>

      <div v-if="loading && !store.memories.length" class="memory-empty">正在读取长期记忆…</div>
      <div v-else-if="!store.memories.length" class="memory-empty">
        <strong>还没有长期记忆</strong>
        <p>可以手动添加，也可以直接在对话中说出你的偏好或约定。</p>
      </div>
      <ul v-else class="memory-list">
        <li
          v-for="memory in store.memories"
          :key="memory.id"
          class="memory-item"
          :class="{ 'is-disabled': !memory.enabled }"
        >
          <template v-if="editingId === memory.id">
            <div class="memory-edit">
              <select v-model="editCategory" aria-label="记忆类型">
                <option value="PREFERENCE">偏好</option>
                <option value="AGREEMENT">约定</option>
                <option value="FACT">事实</option>
              </select>
              <textarea v-model="editContent" rows="2" maxlength="500" aria-label="记忆内容" />
              <div class="memory-edit__actions">
                <button type="button" :disabled="busyId === memory.id || !editContent.trim()" @click="saveEdit(memory.id)">
                  保存
                </button>
                <button type="button" :disabled="busyId === memory.id" @click="cancelEdit">取消</button>
              </div>
            </div>
          </template>
          <template v-else>
            <div class="memory-item__main">
              <div class="memory-item__meta">
                <span :data-category="memory.category">{{ CATEGORY_LABELS[memory.category] }}</span>
                <i :class="{ active: memory.enabled }" aria-hidden="true" />
                <em>{{ memory.enabled ? '参与对话' : '已停用' }}</em>
                <small v-if="memory.sourceConversationId">来自对话</small>
              </div>
              <p>{{ memory.content }}</p>
            </div>
            <div class="memory-item__actions">
              <button
                type="button"
                :disabled="!store.memoryEnabled || busyId === memory.id"
                @click="toggleMemory(memory)"
              >
                {{ memory.enabled ? '停用' : '启用' }}
              </button>
              <button
                type="button"
                :disabled="!store.memoryEnabled || busyId === memory.id"
                @click="startEdit(memory)"
              >
                编辑
              </button>
              <button
                type="button"
                class="memory-item__delete"
                :disabled="busyId === memory.id"
                @click="removeMemory(memory.id, memory.content)"
              >
                删除
              </button>
            </div>
          </template>
        </li>
      </ul>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAiStore } from '@/stores/ai.store'
import { useAiAuth } from '@/modules/ai/composables/useAiAuth'
import { useToast } from '@/composables/useToast'
import type { AiMemoryCategory, AiMemoryItem } from '@/shared/types/ai'

const CATEGORY_LABELS: Record<AiMemoryCategory, string> = {
  PREFERENCE: '偏好',
  AGREEMENT: '约定',
  FACT: '事实',
}

const store = useAiStore()
const router = useRouter()
const toast = useToast()
const { isLoggedIn } = useAiAuth()
const loading = ref(false)
const adding = ref(false)
const busyId = ref<number | null>(null)
const newContent = ref('')
const newCategory = ref<AiMemoryCategory>('PREFERENCE')
const editingId = ref<number | null>(null)
const editContent = ref('')
const editCategory = ref<AiMemoryCategory>('PREFERENCE')

const enabledCount = computed(() => store.memories.filter((item) => item.enabled).length)

async function refresh() {
  if (!isLoggedIn.value) return
  loading.value = true
  try {
    await store.refreshMemories()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '长期记忆加载失败')
  } finally {
    loading.value = false
  }
}

async function addMemory() {
  const content = newContent.value.trim()
  if (!content || adding.value) return
  adding.value = true
  try {
    await store.addMemory(content, newCategory.value)
    newContent.value = ''
    toast.success('已加入长期记忆')
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '记忆保存失败')
  } finally {
    adding.value = false
  }
}

function startEdit(memory: AiMemoryItem) {
  editingId.value = memory.id
  editContent.value = memory.content
  editCategory.value = memory.category
}

function cancelEdit() {
  editingId.value = null
  editContent.value = ''
}

async function saveEdit(id: number) {
  const content = editContent.value.trim()
  if (!content) return
  busyId.value = id
  try {
    await store.editMemory(id, { content, category: editCategory.value })
    cancelEdit()
    toast.success('记忆已更新')
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '记忆更新失败')
  } finally {
    busyId.value = null
  }
}

async function toggleMemory(memory: AiMemoryItem) {
  busyId.value = memory.id
  try {
    await store.editMemory(memory.id, {
      content: memory.content,
      category: memory.category,
      enabled: !memory.enabled,
    })
    toast.success(memory.enabled ? '已停用这条记忆' : '已启用这条记忆')
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '操作失败')
  } finally {
    busyId.value = null
  }
}

async function removeMemory(id: number, content: string) {
  if (!window.confirm(`确定删除这条记忆吗？\n\n${content}`)) return
  busyId.value = id
  try {
    await store.removeMemory(id)
    if (editingId.value === id) cancelEdit()
    toast.success('记忆已删除')
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '记忆删除失败')
  } finally {
    busyId.value = null
  }
}

function goLogin() {
  void router.push({ path: '/login', query: { redirect: '/ask' } })
}

onMounted(() => {
  if (store.memories.length) return
  void refresh()
})
</script>

<style scoped>
.memory-panel {
  display: flex;
  min-height: 0;
  flex-direction: column;
  gap: 20px;
  color: #182230;
}
.memory-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}
.memory-eyebrow {
  color: #667085;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.16em;
}
.memory-head h2 {
  margin: 6px 0 0;
  font-size: 28px;
  line-height: 1.1;
}
.memory-head p {
  max-width: 640px;
  margin: 9px 0 0;
  color: #667085;
  font-size: 13px;
  line-height: 1.7;
}
.memory-count {
  flex: none;
  padding: 7px 12px;
  border: 1px solid #d0d5dd;
  border-radius: 999px;
  color: #475467;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}
.memory-tip,
.memory-disabled-notice,
.memory-login,
.memory-empty {
  border: 1px solid #e4e7ec;
  border-radius: 14px;
  background: #f8fafc;
}
.memory-tip {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 14px;
}
.memory-tip span {
  flex: none;
  padding: 5px 8px;
  border-radius: 7px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 11px;
  font-weight: 800;
}
.memory-tip p {
  margin: 0;
  color: #475467;
  font-size: 12px;
  line-height: 1.6;
}
.memory-disabled-notice {
  padding: 11px 14px;
  border-color: #fedf89;
  background: #fffaeb;
  color: #93370d;
  font-size: 12px;
}
.memory-add {
  display: grid;
  grid-template-columns: 118px minmax(0, 1fr) auto;
  align-items: stretch;
  gap: 10px;
}
.memory-add select,
.memory-add textarea,
.memory-edit select,
.memory-edit textarea {
  min-width: 0;
  border: 1px solid #d0d5dd;
  border-radius: 11px;
  background: #fff;
  color: #182230;
  font: inherit;
  outline: none;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.memory-add select,
.memory-add textarea {
  padding: 10px 12px;
  font-size: 13px;
}
.memory-add select:focus,
.memory-add textarea:focus,
.memory-edit select:focus,
.memory-edit textarea:focus {
  border-color: #667085;
  box-shadow: 0 0 0 3px rgb(102 112 133 / 0.1);
}
.memory-add textarea,
.memory-edit textarea {
  resize: vertical;
  line-height: 1.55;
}
.memory-add button,
.memory-edit__actions button,
.memory-login button {
  border: 0;
  border-radius: 11px;
  background: #111318;
  color: #fff;
  cursor: pointer;
  font: inherit;
  font-size: 12px;
  font-weight: 800;
  padding: 0 18px;
}
.memory-add button:disabled,
.memory-edit__actions button:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}
.memory-empty,
.memory-login {
  display: grid;
  justify-items: center;
  gap: 7px;
  padding: 34px 20px;
  text-align: center;
}
.memory-empty strong,
.memory-login strong {
  font-size: 15px;
}
.memory-empty p,
.memory-login p {
  margin: 0;
  color: #667085;
  font-size: 12px;
}
.memory-login button {
  min-height: 38px;
  margin-top: 8px;
}
.memory-list {
  display: flex;
  min-height: 0;
  flex-direction: column;
  gap: 10px;
  margin: 0;
  padding: 0;
  overflow-y: auto;
  list-style: none;
}
.memory-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 15px;
  border: 1px solid #e4e7ec;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 6px 18px rgb(15 23 42 / 0.035);
}
.memory-item.is-disabled {
  background: #f9fafb;
  opacity: 0.72;
}
.memory-item__main {
  min-width: 0;
  flex: 1;
}
.memory-item__meta {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #667085;
  font-size: 11px;
}
.memory-item__meta span {
  padding: 3px 7px;
  border-radius: 6px;
  background: #eef2ff;
  color: #4f46e5;
  font-weight: 800;
}
.memory-item__meta span[data-category='AGREEMENT'] {
  background: #ecfdf3;
  color: #027a48;
}
.memory-item__meta span[data-category='FACT'] {
  background: #fff7ed;
  color: #b54708;
}
.memory-item__meta i {
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: #98a2b3;
}
.memory-item__meta i.active {
  background: #12b76a;
}
.memory-item__meta em,
.memory-item__meta small {
  font-style: normal;
}
.memory-item__meta small {
  margin-left: auto;
  color: #98a2b3;
}
.memory-item__main p {
  margin: 9px 0 0;
  color: #273142;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.memory-item__actions {
  display: flex;
  flex: none;
  gap: 6px;
}
.memory-item__actions button {
  min-height: 30px;
  padding: 0 10px;
  border: 1px solid #d0d5dd;
  border-radius: 8px;
  background: #fff;
  color: #475467;
  cursor: pointer;
  font: inherit;
  font-size: 11px;
  font-weight: 700;
}
.memory-item__actions button:hover:not(:disabled) {
  border-color: #667085;
  color: #101828;
}
.memory-item__actions button:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}
.memory-item__actions .memory-item__delete {
  border-color: #fecdca;
  color: #d92d20;
}
.memory-edit {
  display: grid;
  width: 100%;
  gap: 9px;
}
.memory-edit select,
.memory-edit textarea {
  padding: 10px 12px;
  font-size: 13px;
}
.memory-edit__actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.memory-edit__actions button {
  min-height: 34px;
  padding: 0 14px;
}
.memory-edit__actions button:last-child {
  border: 1px solid #d0d5dd;
  background: #fff;
  color: #475467;
}
@media (max-width: 640px) {
  .memory-head {
    flex-direction: column;
  }
  .memory-add {
    grid-template-columns: 1fr;
  }
  .memory-add button {
    min-height: 40px;
  }
  .memory-tip {
    align-items: flex-start;
    flex-direction: column;
  }
  .memory-item {
    flex-direction: column;
  }
  .memory-item__actions {
    width: 100%;
  }
  .memory-item__actions button {
    flex: 1;
  }
}
</style>
