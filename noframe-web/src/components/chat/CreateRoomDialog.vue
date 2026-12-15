<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="close">
        <div class="dialog">
          <header>
            <div>
              <p class="eyebrow">NEW GROUP</p>
              <h3>创建聊天室</h3>
            </div>
            <button aria-label="关闭" @click="close">✕</button>
          </header>
          <p class="rule">聊天室至少需要 3 人：你 + 至少 2 位好友。</p>

          <label class="field-label">聊天室名称</label>
          <input v-model="name" maxlength="40" placeholder="例如：深夜代码局" class="name-input" />

          <div class="friend-head">
            <span>选择好友</span>
            <span>{{ selected.size }} SELECTED</span>
          </div>
          <div v-if="loading" class="empty">加载好友…</div>
          <div v-else-if="friends.length === 0" class="empty">
            还没有好友，先去好友面板添加好友。
          </div>
          <div v-else class="friend-grid">
            <button
              v-for="friend in friends"
              :key="friend.userId"
              type="button"
              class="friend"
              :class="{ active: selected.has(friend.userId) }"
              @click="toggle(friend.userId)"
            >
              <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="42" :online="friend.online" />
              <span>{{ friend.nickname }}</span>
              <span class="check">{{ selected.has(friend.userId) ? '✓' : '' }}</span>
            </button>
          </div>

          <p v-if="error" class="error">{{ error }}</p>
          <div class="actions">
            <BaseButton variant="ghost" @click="close">取消</BaseButton>
            <BaseButton :disabled="!canCreate" :loading="creating" @click="submit">创建聊天室</BaseButton>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import BaseButton from '@/components/ui/BaseButton.vue'
import ChatAvatar from './ChatAvatar.vue'
import { listFriends, type FriendVO } from '@/api/chat'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ (e: 'close'): void; (e: 'created'): void }>()

const chat = useChatStore()

useBodyScrollLock(() => props.open)
const friends = ref<FriendVO[]>([])
const selected = ref<Set<number>>(new Set())
const name = ref('')
const loading = ref(false)
const creating = ref(false)
const error = ref('')

const canCreate = computed(() => name.value.trim().length > 0 && selected.value.size >= 2)

watch(
  () => props.open,
  async (open) => {
    if (!open) return
    name.value = ''
    selected.value = new Set()
    error.value = ''
    loading.value = true
    try {
      friends.value = await listFriends()
    } finally {
      loading.value = false
    }
  },
)

function toggle(userId: number) {
  const next = new Set(selected.value)
  if (next.has(userId)) next.delete(userId)
  else next.add(userId)
  selected.value = next
}

function close() {
  emit('close')
}

async function submit() {
  if (creating.value || !canCreate.value) return
  creating.value = true
  error.value = ''
  try {
    await chat.createGroup(name.value.trim(), [...selected.value])
    emit('created')
    close()
  } catch (err) {
    error.value = (err as Error).message
  } finally {
    creating.value = false
  }
}
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 94;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
}
.dialog {
  width: min(520px, 100%);
  max-height: 86vh;
  overflow-y: auto;
  padding-bottom: 20px;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
}
header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px 22px 10px;
}
header h3 {
  margin: 8px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  font-weight: 600;
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
}
header button:hover {
  color: rgb(var(--acid-rgb));
}
.rule {
  margin: 0 22px 18px;
  padding: 10px 12px;
  border-left: 2px solid rgb(var(--acid-rgb));
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.04);
}
.field-label,
.friend-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 0 22px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.name-input {
  width: calc(100% - 44px);
  height: 42px;
  margin: 0 22px 20px;
  padding: 0 12px;
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb));
  font-size: 14px;
  outline: none;
}
.name-input:focus {
  border-color: rgb(var(--acid-rgb) / 0.55);
}
.friend-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin: 0 22px;
}
.friend {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  text-align: left;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: all 0.2s;
}
.friend:hover {
  border-color: rgb(var(--paper-rgb) / 0.25);
}
.friend.active {
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.05);
}
.friend > span:nth-child(2) {
  min-width: 0;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
}
.check {
  width: 16px;
  color: rgb(var(--acid-rgb));
  font-size: 11px;
}
.error {
  margin: 14px 22px 0;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.empty {
  margin: 0 22px;
  padding: 26px 10px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
  border: 1px dashed rgb(var(--paper-rgb) / 0.12);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin: 20px 22px 0;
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
