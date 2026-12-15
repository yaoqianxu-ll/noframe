<script setup lang="ts">
import { LogIn, X } from 'lucide-vue-next';
import { nextTick, onBeforeUnmount, ref, watch } from 'vue';
import { useRouter } from 'vue-router';

import { aiLoginPromptVisible, closeAiLoginPrompt } from '@/modules/ai/composables/useAiAuth';

const router = useRouter();
const loginButtonRef = ref<HTMLButtonElement | null>(null);

watch(aiLoginPromptVisible, (visible) => {
  if (!visible) return;
  void nextTick(() => loginButtonRef.value?.focus());
});

onBeforeUnmount(() => {
  closeAiLoginPrompt();
});

const close = () => {
  closeAiLoginPrompt();
};

const goLogin = () => {
  closeAiLoginPrompt();
  void router.push({ path: '/login', query: { redirect: '/ask' } });
};
</script>

<template>
  <Teleport to="body">
    <Transition name="login-required">
      <div
        v-if="aiLoginPromptVisible"
        class="ai-login-required"
        role="dialog"
        aria-modal="true"
        aria-labelledby="ai-login-required-title"
        aria-describedby="ai-login-required-desc"
        @click.self="close"
        @keydown.esc.window="close"
      >
        <div class="ai-login-required__card">
          <button class="ai-login-required__close" type="button" aria-label="关闭登录提示" title="关闭" @click="close">
            <X :size="18" :stroke-width="2.2" />
          </button>
          <span class="ai-login-required__icon" aria-hidden="true">
            <LogIn :size="24" :stroke-width="2" />
          </span>
          <h2 id="ai-login-required-title" class="ai-login-required__title">登录后再开始对话</h2>
          <p id="ai-login-required-desc" class="ai-login-required__desc">
            与 NOFRAME 数字人对话需要登录账号，登录后可以保存对话历史、使用技能并上传图片。
          </p>
          <div class="ai-login-required__actions">
            <button class="ai-login-required__ghost" type="button" @click="close">稍后再说</button>
            <button ref="loginButtonRef" class="ai-login-required__primary" type="button" @click="goLogin">
              去登录
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.ai-login-required {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgb(24 24 27 / 0.42);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}
.ai-login-required__card {
  position: relative;
  width: min(420px, 100%);
  padding: 34px 28px 26px;
  border: 1px solid #e4e4e7;
  border-radius: 20px;
  background: #fff;
  color: #18181b;
  text-align: center;
  box-shadow: 0 24px 80px rgb(24 24 27 / 0.22);
}
.ai-login-required__close {
  position: absolute;
  top: 14px;
  right: 14px;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: #71717a;
  cursor: pointer;
  font-family: inherit;
  transition: background-color 0.18s ease, color 0.18s ease;
}
.ai-login-required__close:hover {
  background: #f4f4f5;
  color: #18181b;
}
.ai-login-required__icon {
  display: grid;
  width: 56px;
  height: 56px;
  margin: 0 auto 18px;
  place-items: center;
  border-radius: 16px;
  background: #f4f4f5;
  color: #18181b;
}
.ai-login-required__title {
  margin: 0;
  font-size: 19px;
  font-weight: 650;
  letter-spacing: 0.01em;
}
.ai-login-required__desc {
  max-width: 300px;
  margin: 10px auto 0;
  color: #71717a;
  font-size: 13px;
  line-height: 1.7;
}
.ai-login-required__actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 24px;
}
.ai-login-required__ghost,
.ai-login-required__primary {
  min-height: 42px;
  border-radius: 12px;
  cursor: pointer;
  font-family: inherit;
  font-size: 14px;
  transition: background-color 0.18s ease, border-color 0.18s ease;
}
.ai-login-required__ghost {
  border: 1px solid #e4e4e7;
  background: #fff;
  color: #3f3f46;
}
.ai-login-required__ghost:hover {
  border-color: #d4d4d8;
  background: #fafafa;
}
.ai-login-required__primary {
  border: 1px solid #18181b;
  background: #18181b;
  color: #fafafa;
  font-weight: 600;
}
.ai-login-required__primary:hover {
  border-color: #27272a;
  background: #27272a;
}
.ai-login-required__close:focus-visible,
.ai-login-required__ghost:focus-visible,
.ai-login-required__primary:focus-visible {
  outline: 2px solid #a1a1aa;
  outline-offset: 2px;
}
.login-required-enter-active,
.login-required-leave-active {
  transition: opacity 0.18s ease;
}
.login-required-enter-active .ai-login-required__card,
.login-required-leave-active .ai-login-required__card {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.18s ease;
}
.login-required-enter-from,
.login-required-leave-to {
  opacity: 0;
}
.login-required-enter-from .ai-login-required__card,
.login-required-leave-to .ai-login-required__card {
  opacity: 0;
  transform: translateY(12px) scale(0.97);
}
@media (prefers-reduced-motion: reduce) {
  .login-required-enter-active,
  .login-required-leave-active,
  .login-required-enter-active .ai-login-required__card,
  .login-required-leave-active .ai-login-required__card {
    transition: none;
  }
}
@media (max-width: 480px) {
  .ai-login-required {
    padding: 20px;
  }
  .ai-login-required__card {
    padding: 30px 22px 22px;
  }
}
</style>
