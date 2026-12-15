<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog">
          <header>
            <div>
              <p class="eyebrow">INVITE</p>
              <h3>邀请好友加入</h3>
            </div>
            <button aria-label="关闭" @click="emit('close')">✕</button>
          </header>
          <p class="rule">被邀请者会在通知中心收到加入邀请，点击通知即可进群。</p>

          <div v-if="loading" class="empty">加载好友…</div>
          <div v-else-if="available.length === 0" class="empty">好友都已在群里，或你还没有好友。</div>
          <div v-else class="friend-list">
            <button
              v-for="friend in available"
              :key="friend.userId"
              type="button"
              class="friend"
              :class="{ active: selected.has(friend.userId) }"
              @click="toggle(friend.userId)"
            >
              <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="40" :online="friend.online" />
              <div>
                <strong>{{ friend.nickname }}</strong>
                <span>@{{ friend.username }}</span>
              </div>
              <span class="check">{{ selected.has(friend.userId) ? '✓' : '' }}</span>
            </button>
          </div>

          <p v-if="error" class="error">{{ error }}</p>
          <div class="actions">
            <BaseButton variant="ghost" @click="emit('close')">取消</BaseButton>
            <BaseButton :disabled="selected.size === 0" :loading="sending" @click="submit">
              发送邀请（{{ selected.size }}）
            </BaseButton>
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
import { listFriends, type ChatRoomVO, type FriendVO } from '@/api/chat'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{
  open: boolean
  room: ChatRoomVO | null
}>()
const emit = defineEmits<{ (e: 'close'): void; (e: 'sent'): void }>()

const chat = useChatStore()

useBodyScrollLock(() => props.open)
const friends = ref<FriendVO[]>([])
const selected = ref<Set<number>>(new Set())
const loading = ref(false)
const sending = ref(false)
const error = ref('')

const available = computed(() => {
  const memberIds = new Set((props.room?.members || []).map((member) => member.userId))
  return friends.value.filter((friend) => !memberIds.has(friend.userId))
})

watch(
  () => props.open,
  async (open) => {
    if (!open) return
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

async function submit() {
  if (sending.value || !props.room || selected.value.size === 0) return
  sending.value = true
  error.value = ''
  try {
    await chat.invite(props.room.id, [...selected.value])
    emit('sent')
    emit('close')
  } catch (err) {
    error.value = (err as Error).message
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 95;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
}
.dialog {
  width: min(440px, 100%);
  max-height: 82vh;
  display: flex;
  flex-direction: column;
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
  font-size: 22px;
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
}
.rule {
  margin: 0 22px 14px;
  padding: 9px 12px;
  border-left: 2px solid rgb(var(--acid-rgb));
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.04);
}
.friend-list {
  overflow-y: auto;
  padding: 0 22px;
}
.friend {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 8px 4px;
  text-align: left;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.06);
}
.friend.active {
  background: rgb(var(--acid-rgb) / 0.05);
}
.friend div {
  min-width: 0;
  flex: 1;
}
.friend strong {
  display: block;
  font-size: 13px;
  font-weight: 500;
}
.friend div span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.check {
  width: 18px;
  color: rgb(var(--acid-rgb));
}
.empty {
  margin: 0 22px;
  padding: 30px 10px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
  border: 1px dashed rgb(var(--paper-rgb) / 0.12);
}
.error {
  margin: 12px 22px 0;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 18px 22px 20px;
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
