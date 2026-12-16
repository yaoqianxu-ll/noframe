<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import { computed, onMounted } from 'vue';
import { useRoute } from 'vue-router';

import DesktopAi from '@/modules/ai/components/DesktopAi.vue';
import MobileAi from '@/modules/ai/components/MobileAi.vue';
import LoginRequiredDialog from '@/modules/ai/components/LoginRequiredDialog.vue';
import AiMemoryDrawer from '@/modules/ai/components/AiMemoryDrawer.vue';
import AiDistillDialog from '@/modules/ai/components/AiDistillDialog.vue';
import { openAiLoginPrompt } from '@/modules/ai/composables/useAiAuth';
import { useAiStore } from '@/stores/ai.store';
import { useAuthStore } from '@/stores/auth';
import type { AiAskOptions, AiInteractionRequest } from '@/shared/types/ai';

const aiStore = useAiStore();
const auth = useAuthStore();
const route = useRoute();

onMounted(async () => {
  const initialQuery = typeof route.query.q === 'string' ? route.query.q.trim() : '';
  // 先把 q 从地址栏抹掉再发送，避免 router.replace 与流式请求竞争；
  // 用 history.replaceState 而不是 router.replace，后者会触发路由更新并打断已发起的请求。
  if (initialQuery && typeof window !== 'undefined') {
    const url = new URL(window.location.href);
    url.searchParams.delete('q');
    window.history.replaceState(window.history.state, '', `${url.pathname}${url.search}${url.hash}`);
  }

  await aiStore.bootstrap({ fresh: true });
  if (!initialQuery || !aiStore.payload) return;
  // 未登录时不直接发起提问，改为弹出登录提示，登录后回到对话页。
  if (!auth.isLoggedIn) {
    openAiLoginPrompt();
    return;
  }
  void aiStore.ask(initialQuery, []);
});

const payload = computed(() => aiStore.payload);
const sending = computed(() => aiStore.sending);
const loading = computed(() => aiStore.loading);
const loadingConversation = computed(() => aiStore.loadingConversation);
const error = computed(() => aiStore.error);

const ask = (content: string, imageUrls: string[] = [], options: AiAskOptions = {}) => {
  void aiStore.ask(content, imageUrls, options);
};

const startNewConversation = () => {
  aiStore.startNewConversation();
};

const loadConversation = (conversationId: string) => {
  void aiStore.loadConversation(conversationId);
};

const stop = () => {
  aiStore.cancel();
};

const reloadAi = () => {
  void aiStore.bootstrap({ fresh: true });
};

const submitInteraction = (request: AiInteractionRequest, value: unknown) => {
  void aiStore.respondInteraction(request, value);
};

const cancelInteraction = (request: AiInteractionRequest) => {
  void aiStore.respondInteraction(request, undefined, 'cancel');
};
</script>

<template>
  <main class="ai-page">
    <template v-if="payload">
      <DesktopAi
        :payload="payload"
        :sending="sending"
        :loading-conversation="loadingConversation"
        @ask="ask"
        @new-conversation="startNewConversation"
        @select-conversation="loadConversation"
        @stop="stop"
        @interaction-submit="submitInteraction"
        @interaction-cancel="cancelInteraction"
      />
      <MobileAi
        :payload="payload"
        :sending="sending"
        :loading-conversation="loadingConversation"
        @ask="ask"
        @new-conversation="startNewConversation"
        @select-conversation="loadConversation"
        @stop="stop"
        @interaction-submit="submitInteraction"
        @interaction-cancel="cancelInteraction"
      />
    </template>
    <div v-else-if="loading" class="ai-page__loading">
      <span />
      <p>数字人正在连接</p>
    </div>
    <div v-else class="ai-page__error" role="alert">
      <strong>助手暂时无法连接</strong>
      <p>{{ error || '请检查服务状态后重试' }}</p>
      <button type="button" @click="reloadAi">重新连接</button>
    </div>
    <LoginRequiredDialog />
    <AiMemoryDrawer />
    <AiDistillDialog />
  </main>
</template>

<style scoped>
.ai-page {
  --sh-background: #fafafa;
  --sh-foreground: #18181b;
  --sh-card: #ffffff;
  --sh-card-foreground: #18181b;
  --sh-popover: #ffffff;
  --sh-popover-foreground: #18181b;
  --sh-primary: #18181b;
  --sh-primary-foreground: #fafafa;
  --sh-secondary: #f4f4f5;
  --sh-secondary-foreground: #18181b;
  --sh-muted: #f4f4f5;
  --sh-muted-foreground: #71717a;
  --sh-accent: #f4f4f5;
  --sh-accent-foreground: #18181b;
  --sh-destructive: #dc2626;
  --sh-border: #e4e4e7;
  --sh-input: #e4e4e7;
  --sh-ring: #a1a1aa;
  --sh-sidebar: #ffffff;
  --sh-sidebar-foreground: #3f3f46;
  --sh-sidebar-accent: #f4f4f5;
  height: 100vh;
  min-height: 100vh;
  overflow: hidden;
  background: var(--sh-background, #fafafa);
  color: var(--sh-foreground, #18181b);
}

:deep(.ai-page__mobile) {
  display: none;
}

.ai-page__loading {
  display: grid;
  min-height: 100vh;
  place-items: center;
  gap: 14px;
  color: var(--sh-muted-foreground, #71717a);
}

.ai-page__loading span {
  width: 34px;
  height: 34px;
  border: 2px solid var(--sh-border, #e4e4e7);
  border-top-color: var(--sh-primary, #18181b);
  border-radius: 50%;
  animation: spin 900ms linear infinite;
}

.ai-page__loading p {
  margin: 0;
  font-size: 13px;
}

.ai-page__error {
  display: grid;
  min-height: 100vh;
  place-content: center;
  justify-items: center;
  gap: 8px;
  color: var(--sh-muted-foreground, #71717a);
  text-align: center;
}

.ai-page__error strong {
  color: var(--sh-foreground, #18181b);
  font-size: 18px;
}

.ai-page__error p {
  margin: 0;
  color: var(--sh-muted-foreground, #71717a);
  font-size: 13px;
}

.ai-page__error button {
  min-height: 34px;
  padding: 0 14px;
  border: 1px solid var(--sh-border, #e4e4e7);
  border-radius: 6px;
  background: var(--sh-primary, #18181b);
  color: var(--sh-primary-foreground, #fafafa);
  cursor: pointer;
  font-family: inherit;
  font-size: 13px;
}

.ai-page__error button:hover {
  background: #27272a;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 767px) {
  :deep(.ai-page__desktop) {
    display: none;
  }

  :deep(.ai-page__mobile) {
    display: block;
  }
}
</style>
