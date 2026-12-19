<template>
  <Teleport to="body">
    <Transition name="login-gate">
      <div
        v-if="open"
        class="login-gate"
        role="dialog"
        aria-modal="true"
        aria-labelledby="login-gate-title"
        aria-describedby="login-gate-desc"
        @click.self="close"
      >
        <div class="login-gate-card">
          <button type="button" class="login-gate-close" aria-label="关闭登录提示" @click="close">
            <X :size="18" />
          </button>
          <span class="login-gate-icon" aria-hidden="true">
            <LogIn :size="22" />
          </span>
          <h2 id="login-gate-title" class="login-gate-title">{{ title }}</h2>
          <p id="login-gate-desc" class="login-gate-desc">{{ description }}</p>
          <div class="login-gate-actions">
            <button type="button" class="login-gate-ghost" @click="close">稍后再说</button>
            <button ref="primaryRef" type="button" class="login-gate-primary" @click="goLogin">
              {{ actionText }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LogIn, X } from 'lucide-vue-next'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'

const props = withDefaults(
  defineProps<{
    open: boolean
    title?: string
    description?: string
    actionText?: string
    redirect?: string
  }>(),
  {
    title: '登录后查看更多',
    description: '登录后即可查看个人主页、点赞评论并使用站内社交功能。',
    actionText: '去登录',
    redirect: '',
  },
)

const emit = defineEmits<{ (e: 'close'): void }>()

const router = useRouter()
const route = useRoute()
const primaryRef = ref<HTMLButtonElement | null>(null)

useBodyScrollLock(() => props.open)

function close() {
  emit('close')
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    close()
  }
}

watch(
  () => props.open,
  (open) => {
    if (open) {
      window.addEventListener('keydown', onKeydown)
      void nextTick(() => primaryRef.value?.focus())
    } else {
      window.removeEventListener('keydown', onKeydown)
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})

function goLogin() {
  const target = props.redirect || route.fullPath
  close()
  void router.push({ name: 'login', query: { redirect: target } })
}
</script>

<style scoped>
.login-gate {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgb(10 10 11 / 0.55);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}
.login-gate-card {
  position: relative;
  width: min(400px, 100%);
  padding: 34px 28px 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
  text-align: center;
  box-shadow: 0 30px 100px rgb(0 0 0 / 0.45);
}
.login-gate-close {
  position: absolute;
  top: 12px;
  right: 12px;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 0;
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.45);
  cursor: pointer;
  transition: color 0.2s;
}
.login-gate-close:hover {
  color: rgb(var(--acid-rgb));
}
.login-gate-icon {
  display: grid;
  place-items: center;
  width: 54px;
  height: 54px;
  margin: 0 auto 18px;
  border-radius: 16px;
  border: 1px solid rgb(var(--acid-rgb) / 0.3);
  background: rgb(var(--acid-rgb) / 0.1);
  color: rgb(var(--acid-rgb));
}
.login-gate-title {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: -0.01em;
}
.login-gate-desc {
  max-width: 300px;
  margin: 10px auto 0;
  color: rgb(var(--paper-rgb) / 0.55);
  font-size: 13px;
  line-height: 1.75;
}
.login-gate-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 24px;
}
.login-gate-ghost,
.login-gate-primary {
  min-height: 42px;
  padding: 0 14px;
  border-radius: 2px;
  cursor: pointer;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.12em;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s;
}
.login-gate-ghost {
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.78);
}
.login-gate-ghost:hover {
  border-color: rgb(var(--paper-rgb) / 0.4);
  color: rgb(var(--paper-rgb));
}
.login-gate-primary {
  border: 1px solid rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-weight: 600;
}
.login-gate-primary:hover {
  filter: brightness(1.06);
}
.login-gate-close:focus-visible,
.login-gate-ghost:focus-visible,
.login-gate-primary:focus-visible {
  outline: 2px solid rgb(var(--acid-rgb) / 0.7);
  outline-offset: 2px;
}
.login-gate-enter-active,
.login-gate-leave-active {
  transition: opacity 0.18s ease;
}
.login-gate-enter-active .login-gate-card,
.login-gate-leave-active .login-gate-card {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.18s ease;
}
.login-gate-enter-from,
.login-gate-leave-to {
  opacity: 0;
}
.login-gate-enter-from .login-gate-card,
.login-gate-leave-to .login-gate-card {
  opacity: 0;
  transform: translateY(12px) scale(0.97);
}
@media (prefers-reduced-motion: reduce) {
  .login-gate-enter-active,
  .login-gate-leave-active,
  .login-gate-enter-active .login-gate-card,
  .login-gate-leave-active .login-gate-card {
    transition: none;
  }
}
</style>
