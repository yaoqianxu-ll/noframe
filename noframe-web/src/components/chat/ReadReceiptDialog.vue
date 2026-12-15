<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog">
          <header>
            <div>
              <p class="eyebrow">READ RECEIPTS</p>
              <h3>已读详情</h3>
            </div>
            <button aria-label="关闭" @click="emit('close')">✕</button>
          </header>
          <p class="hint">消息 #{{ message?.id }} · {{ readers.length }} 人已读</p>
          <div v-if="loading" class="empty">加载中…</div>
          <div v-else-if="error" class="empty">{{ error }}</div>
          <div v-else-if="readers.length === 0" class="empty">还没有人读到这里</div>
          <div v-else class="reader-list">
            <div v-for="reader in readers" :key="reader.userId" class="reader">
              <ChatAvatar :src="reader.avatar" :name="reader.nickname" :size="36" :online="reader.online" />
              <div>
                <strong>{{ reader.nickname }}</strong>
                <span>@{{ reader.username }}</span>
              </div>
              <time>{{ reader.readTime ? formatDateTime(reader.readTime) : '已读' }}</time>
            </div>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import ChatAvatar from './ChatAvatar.vue'
import { listMessageReaders, type ChatMemberVO, type ChatMessageVO } from '@/api/chat'
import { formatDateTime } from '@/lib/utils'

const props = defineProps<{
  open: boolean
  roomId: number
  message: ChatMessageVO | null
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

useBodyScrollLock(() => props.open)

const readers = ref<ChatMemberVO[]>([])
const loading = ref(false)
const error = ref('')

watch(
  () => [props.open, props.message?.id],
  async () => {
    if (!props.open || !props.message) return
    loading.value = true
    error.value = ''
    try {
      readers.value = await listMessageReaders(props.roomId, props.message.id)
    } catch (err) {
      error.value = (err as Error).message || '加载失败'
    } finally {
      loading.value = false
    }
  },
  { immediate: true },
)
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 96;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
}
.dialog {
  width: min(380px, 100%);
  max-height: 70vh;
  display: flex;
  flex-direction: column;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
}
header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 20px 12px;
}
header h3 {
  margin: 8px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
}
header button:hover {
  color: rgb(var(--acid-rgb));
}
.hint {
  margin: 0;
  padding: 0 20px 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.reader-list {
  overflow-y: auto;
  padding: 8px 0;
}
.reader {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 20px;
}
.reader div {
  min-width: 0;
  flex: 1;
}
.reader strong {
  display: block;
  font-size: 13px;
  font-weight: 500;
}
.reader span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.reader time {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb));
}
.empty {
  padding: 40px 20px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
