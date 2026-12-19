<template>
  <div class="quick-capture">
    <button
      type="button"
      class="qc-trigger"
      aria-label="记录一条灵感"
      title="记录一条灵感"
      @click="open"
    >
      <span class="qc-plus" aria-hidden="true">＋</span>
      <span class="qc-label">灵感</span>
    </button>

    <Teleport to="body">
      <Transition name="qc-fade">
        <div v-if="visible" class="qc-mask" role="dialog" aria-modal="true" aria-label="快速记录灵感" @click.self="close">
          <div class="qc-card">
            <header class="qc-head">
              <div>
                <p class="qc-eyebrow">QUICK CAPTURE</p>
                <h2>{{ saved ? '已收进灵感箱' : '记一条灵感' }}</h2>
              </div>
              <button type="button" class="qc-close" aria-label="关闭" @click="close">
                <X :size="18" />
              </button>
            </header>

            <div v-if="saved" class="qc-success">
              <span class="qc-check" aria-hidden="true">✓</span>
              <p>之后可以在灵感箱里让 AI 把它扩成提纲，再带入写作。</p>
              <div class="qc-success-actions">
                <button type="button" class="qc-ghost" @click="again">再记一条</button>
                <BaseButton size="sm" @click="goInbox">去灵感箱</BaseButton>
              </div>
            </div>

            <template v-else>
              <div class="qc-field">
                <div class="qc-field-head">
                  <label>内容</label>
                  <span class="qc-count">{{ content.length }} / {{ INSPIRATION_CONTENT_LIMIT }}</span>
                </div>
                <BaseTextarea
                  ref="textareaRef"
                  v-model="content"
                  rows="4"
                  :maxlength="INSPIRATION_CONTENT_LIMIT"
                  placeholder="此刻想到的一句话、一个标题、一段碎片…"
                />
              </div>

              <div class="qc-field">
                <label>链接（可选）</label>
                <BaseInput v-model="url" maxlength="1000" placeholder="https://" />
              </div>

              <div class="qc-field">
                <label>图片（可选，上传或粘贴地址）</label>
                <ImageUploadField v-model="imageUrl" category="notes" business="inspiration" />
              </div>

              <div class="qc-foot">
                <span class="qc-type">将保存为：<strong>{{ typeLabel }}</strong></span>
                <div class="qc-actions">
                  <button type="button" class="qc-ghost" @click="close">取消</button>
                  <BaseButton size="sm" :loading="saving" @click="submit">收进灵感箱</BaseButton>
                </div>
              </div>
            </template>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { X } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseTextarea from '@/components/ui/BaseTextarea.vue'
import ImageUploadField from '@/components/studio/ImageUploadField.vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useToast } from '@/composables/useToast'
import {
  INSPIRATION_CONTENT_LIMIT,
  createInspiration,
  detectInspirationType,
  inspirationTypeLabel,
  resolveInspirationContent,
} from '@/api/inspirations'

const router = useRouter()
const toast = useToast()

const visible = ref(false)
const saved = ref(false)
const saving = ref(false)
const content = ref('')
const url = ref('')
const imageUrl = ref('')
const textareaRef = ref<InstanceType<typeof BaseTextarea> | null>(null)

const typeLabel = computed(() => inspirationTypeLabel(detectInspirationType(content.value, url.value, imageUrl.value)))

useBodyScrollLock(() => visible.value)

function open() {
  saved.value = false
  visible.value = true
}

function close() {
  if (saving.value) return
  visible.value = false
}

function reset() {
  content.value = ''
  url.value = ''
  imageUrl.value = ''
  saved.value = false
}

function again() {
  reset()
  void nextTick(() => {
    const el = textareaRef.value?.$el as HTMLTextAreaElement | undefined
    el?.focus()
  })
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') close()
}

watch(visible, (isVisible) => {
  if (isVisible) {
    window.addEventListener('keydown', onKeydown)
    void nextTick(() => {
      const el = textareaRef.value?.$el as HTMLTextAreaElement | undefined
      el?.focus()
    })
  } else {
    window.removeEventListener('keydown', onKeydown)
    reset()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})

async function submit() {
  if (saving.value) return
  const resolved = resolveInspirationContent(content.value, url.value, imageUrl.value)
  if (!resolved) {
    toast.error('写点什么，或者贴一个链接 / 图片')
    return
  }
  saving.value = true
  try {
    await createInspiration({
      content: resolved,
      type: detectInspirationType(content.value, url.value, imageUrl.value),
      url: url.value.trim() || undefined,
      imageUrl: imageUrl.value.trim() || undefined,
    })
    toast.success('已收进灵感箱')
    saved.value = true
  } catch (error) {
    toast.error((error as Error).message)
  } finally {
    saving.value = false
  }
}

function goInbox() {
  visible.value = false
  void router.push({ name: 'inspiration' })
}
</script>

<style scoped>
.quick-capture {
  pointer-events: none;
}
.qc-trigger {
  position: fixed;
  right: 24px;
  bottom: 152px;
  z-index: 68;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 42px;
  padding: 0 16px 0 12px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  border-radius: 999px;
  background: rgb(var(--ink-rgb) / 0.86);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  box-shadow: 0 12px 30px rgb(0 0 0 / 0.35);
  color: rgb(var(--acid-rgb));
  pointer-events: auto;
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1), background 0.25s;
}
.qc-trigger:hover {
  transform: translateY(-2px);
  background: rgb(var(--acid-rgb) / 0.12);
}
.qc-plus {
  font-size: 16px;
  line-height: 1;
}
.qc-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.16em;
}

.qc-mask {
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
.qc-card {
  width: min(560px, 100%);
  max-height: min(88vh, 720px);
  overflow-y: auto;
  padding: 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
  box-shadow: 0 30px 100px rgb(0 0 0 / 0.45);
}
.qc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}
.qc-eyebrow {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.qc-head h2 {
  margin: 6px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.qc-close {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.qc-close:hover {
  color: rgb(var(--acid-rgb));
}
.qc-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 14px;
}
.qc-field-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.qc-field label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.qc-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.qc-field :deep(input) {
  height: 40px;
}
.qc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 18px;
  flex-wrap: wrap;
}
.qc-type {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.qc-type strong {
  color: rgb(var(--acid-rgb));
}
.qc-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
}
.qc-ghost {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.qc-ghost:hover {
  color: rgb(var(--acid-rgb));
}
.qc-success {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 18px 0 6px;
  text-align: center;
}
.qc-check {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  border-radius: 999px;
  color: rgb(var(--acid-rgb));
  font-size: 20px;
}
.qc-success p {
  margin: 0;
  max-width: 320px;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.55);
}
.qc-success-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 6px;
}

.qc-fade-enter-active,
.qc-fade-leave-active {
  transition: opacity 0.2s ease;
}
.qc-fade-enter-from,
.qc-fade-leave-to {
  opacity: 0;
}
@media (prefers-reduced-motion: reduce) {
  .qc-fade-enter-active,
  .qc-fade-leave-active {
    transition: none;
  }
}
@media (max-width: 640px) {
  .qc-trigger {
    right: 14px;
    bottom: 124px;
    height: 38px;
    padding: 0 12px 0 10px;
  }
  .qc-card {
    padding: 18px;
  }
}
</style>
