<template>
  <Teleport to="body">
    <div class="toast-stack" aria-live="polite">
      <TransitionGroup name="toast">
        <div v-for="item in toast.toasts" :key="item.id" class="toast-item" :class="item.type">
          <CheckCircle2 v-if="item.type === 'success'" :size="16" />
          <AlertCircle v-else-if="item.type === 'error'" :size="16" />
          <Info v-else :size="16" />
          <span>{{ item.message }}</span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { AlertCircle, CheckCircle2, Info } from 'lucide-vue-next'
import { useToast } from '@/composables/useToast'

const toast = useToast()
</script>

<style scoped>
.toast-stack {
  position: fixed;
  top: 92px;
  left: 50%;
  z-index: 3000;
  display: flex;
  width: min(420px, calc(100vw - 32px));
  transform: translateX(-50%);
  flex-direction: column;
  align-items: center;
  gap: 8px;
  pointer-events: none;
}
.toast-item {
  display: flex;
  align-items: center;
  gap: 9px;
  max-width: 100%;
  padding: 11px 16px;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 14px 40px rgb(0 0 0 / 0.35);
  color: rgb(var(--paper-rgb) / 0.85);
  font-size: 12px;
  line-height: 1.5;
}
.toast-item.success {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.toast-item.success :deep(svg) {
  color: rgb(var(--acid-rgb));
}
.toast-item.error {
  border-color: rgb(var(--ember-rgb) / 0.55);
  color: rgb(var(--ember-rgb));
}
.toast-item.info :deep(svg) {
  color: #8fb4ff;
}
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.2s, transform 0.2s;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
@media (max-width: 640px) {
  .toast-stack {
    top: 82px;
  }
}
</style>
