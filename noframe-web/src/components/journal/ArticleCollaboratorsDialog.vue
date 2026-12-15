<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog" role="dialog" aria-label="文章共创者">
          <header>
            <div>
              <p class="eyebrow">CO-CREATORS</p>
              <h2>共同创作</h2>
            </div>
            <button type="button" aria-label="关闭" @click="emit('close')">✕</button>
          </header>

          <p class="hint">点击头像查看用户信息与个人主页。</p>

          <div class="people">
            <button
              v-for="person in collaborators"
              :key="person.userId"
              type="button"
              class="person"
              @click="openProfile(person.userId)"
            >
              <span class="avatar-wrap">
                <ChatAvatar :src="person.avatar" :name="person.nickname || person.username" :size="46" />
              </span>
              <span class="person-main">
                <strong>{{ person.nickname || person.username || '用户' }}</strong>
                <small>@{{ person.username || 'user' }}</small>
              </span>
              <span class="role" :class="{ owner: person.role === 'OWNER' }">
                {{ person.role === 'OWNER' ? '发起人' : '共创者' }}
              </span>
            </button>
          </div>

          <p v-if="!collaborators.length" class="empty">这篇文章暂时没有共创者</p>
        </div>
      </div>
    </Transition>

    <UserProfileDialog :open="profileOpen" :user-id="profileUserId" @close="profileOpen = false" />
  </Teleport>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import ChatAvatar from '@/components/chat/ChatAvatar.vue'
import UserProfileDialog from '@/components/user/UserProfileDialog.vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import type { ArticleCollaboratorVO } from '@/api/content'

const props = defineProps<{
  open: boolean
  collaborators: ArticleCollaboratorVO[]
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

const profileOpen = ref(false)
const profileUserId = ref<number | null>(null)

useBodyScrollLock(() => props.open)

function openProfile(userId: number) {
  profileUserId.value = userId
  profileOpen.value = true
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
  background: rgb(0 0 0 / 0.6);
  backdrop-filter: blur(5px);
}
.dialog {
  width: min(440px, 100%);
  max-height: min(76vh, 640px);
  overflow-y: auto;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 30px 100px rgb(0 0 0 / 0.5);
}
header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px 22px 16px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
header h2 {
  margin: 6px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  font-weight: 600;
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
  font-size: 14px;
}
header button:hover {
  color: rgb(var(--acid-rgb));
}
.hint {
  margin: 0;
  padding: 12px 22px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.35);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.people {
  display: flex;
  flex-direction: column;
}
.person {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 22px;
  text-align: left;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  transition: background 0.2s;
}
.person:hover {
  background: rgb(var(--paper-rgb) / 0.035);
}
.avatar-wrap {
  display: inline-flex;
  border-radius: 999px;
  transition: transform 0.2s;
}
.person:hover .avatar-wrap {
  transform: translateY(-1px);
}
.person-main {
  min-width: 0;
  flex: 1;
}
.person-main strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
}
.person-main small {
  display: block;
  margin-top: 3px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.32);
}
.role {
  flex: none;
  padding: 4px 9px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(96 132 255);
  border: 1px solid rgb(96 132 255 / 0.35);
}
.role.owner {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.empty {
  padding: 36px 20px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.4);
}
</style>
