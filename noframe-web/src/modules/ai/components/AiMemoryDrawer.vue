<template>
  <Teleport to="body">
    <div
      v-if="store.memoryPanelOpen"
      class="memory-drawer-overlay"
      role="presentation"
      @click.self="store.closeMemoryPanel()"
      @keydown.esc.window="store.closeMemoryPanel()"
    >
      <aside class="memory-drawer" role="dialog" aria-modal="true" aria-label="长期记忆管理">
        <button type="button" class="memory-drawer__close" aria-label="关闭长期记忆" @click="store.closeMemoryPanel()">
          <X :size="20" />
        </button>
        <div class="memory-drawer__scroll">
          <AiMemoryPanel />
        </div>
      </aside>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { X } from 'lucide-vue-next'
import { useAiStore } from '@/stores/ai.store'
import AiMemoryPanel from './AiMemoryPanel.vue'

const store = useAiStore()
</script>

<style scoped>
.memory-drawer-overlay {
  position: fixed;
  z-index: 120;
  inset: 0;
  display: flex;
  justify-content: flex-end;
  background: rgb(15 23 42 / 0.32);
  backdrop-filter: blur(4px);
}
.memory-drawer {
  position: relative;
  width: min(680px, 100vw);
  height: 100%;
  overflow: hidden;
  background: #fff;
  box-shadow: -24px 0 60px rgb(15 23 42 / 0.15);
  animation: memory-drawer-in 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}
.memory-drawer__scroll {
  height: 100%;
  padding: 52px 28px 28px;
  overflow-y: auto;
}
.memory-drawer__close {
  position: absolute;
  z-index: 2;
  top: 16px;
  right: 18px;
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border: 1px solid #e4e7ec;
  border-radius: 999px;
  background: #fff;
  color: #475467;
  cursor: pointer;
}
.memory-drawer__close:hover {
  color: #101828;
}
@keyframes memory-drawer-in {
  from {
    transform: translateX(32px);
    opacity: 0;
  }
}
@media (max-width: 640px) {
  .memory-drawer__scroll {
    padding: 56px 16px 22px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .memory-drawer {
    animation: none;
  }
}
</style>
