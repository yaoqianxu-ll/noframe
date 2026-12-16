<template>
  <Teleport to="body">
    <div
      v-if="store.distillTarget"
      class="distill-overlay"
      role="presentation"
      @click.self="close"
      @keydown.esc.window="close"
    >
      <section class="distill-dialog" role="dialog" aria-modal="true" aria-label="把对话沉淀为草稿">
        <button type="button" class="distill-close" aria-label="关闭" @click="close">
          <X :size="19" />
        </button>
        <span class="distill-eyebrow">DISTILL CONVERSATION</span>
        <h2>把这段对话沉淀为草稿</h2>
        <p class="distill-desc">
          会将当前会话的问题、回答与参考资料整理为结构化 Markdown，并创建一份未发布草稿，不会自动公开。
        </p>

        <label class="distill-field">
          <span>草稿标题</span>
          <input v-model="title" maxlength="200" placeholder="输入草稿标题" />
        </label>

        <div class="distill-types" role="radiogroup" aria-label="草稿类型">
          <button
            type="button"
            role="radio"
            :aria-checked="type === 'article'"
            :class="{ active: type === 'article' }"
            @click="type = 'article'"
          >
            <strong>文章草稿</strong>
            <span>进入创作中心继续编辑，作者与版本记录自动归属当前账号。</span>
          </button>
          <button
            type="button"
            role="radio"
            :aria-checked="type === 'note'"
            :class="{ active: type === 'note' }"
            @click="type = 'note'"
          >
            <strong>笔记草稿</strong>
            <span>保存为未发布笔记，可在管理后台继续整理与发布。</span>
          </button>
        </div>

        <div class="distill-actions">
          <button type="button" class="distill-cancel" :disabled="store.distilling" @click="close">取消</button>
          <button type="button" class="distill-submit" :disabled="store.distilling || !title.trim()" @click="submit">
            {{ store.distilling ? '正在整理…' : `保存为${type === 'article' ? '文章' : '笔记'}草稿` }}
          </button>
        </div>
      </section>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { X } from 'lucide-vue-next'
import { useAiStore } from '@/stores/ai.store'
import { useToast } from '@/composables/useToast'

const store = useAiStore()
const router = useRouter()
const toast = useToast()
const type = ref<'note' | 'article'>('article')
const title = ref('')

watch(
  () => store.distillTarget,
  (target) => {
    if (!target) return
    type.value = 'article'
    title.value = `对话整理：${target.title}`.slice(0, 200)
  },
)

function close() {
  if (store.distilling) return
  store.closeDistillDialog()
}

async function submit() {
  if (!title.value.trim() || store.distilling) return
  try {
    const result = await store.distillConversation(type.value, title.value)
    toast.success(result.message || '草稿已创建')
    store.closeDistillDialog()
    if (result.type === 'article' && result.url) {
      await router.push(result.url)
    }
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '对话整理失败')
  }
}
</script>

<style scoped>
.distill-overlay {
  position: fixed;
  z-index: 122;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(15 23 42 / 0.38);
  backdrop-filter: blur(5px);
}
.distill-dialog {
  position: relative;
  width: min(560px, 100%);
  padding: 30px;
  border-radius: 20px;
  background: #fff;
  box-shadow: 0 30px 90px rgb(15 23 42 / 0.22);
  color: #182230;
  animation: distill-in 0.24s cubic-bezier(0.22, 1, 0.36, 1);
}
.distill-close {
  position: absolute;
  top: 16px;
  right: 16px;
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid #e4e7ec;
  border-radius: 999px;
  background: #fff;
  color: #667085;
  cursor: pointer;
}
.distill-eyebrow {
  color: #667085;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.16em;
}
.distill-dialog h2 {
  margin: 8px 0 0;
  font-size: 25px;
  line-height: 1.2;
}
.distill-desc {
  margin: 12px 0 0;
  color: #667085;
  font-size: 13px;
  line-height: 1.7;
}
.distill-field {
  display: grid;
  gap: 7px;
  margin-top: 22px;
  color: #475467;
  font-size: 12px;
  font-weight: 700;
}
.distill-field input {
  min-height: 44px;
  padding: 0 13px;
  border: 1px solid #d0d5dd;
  border-radius: 11px;
  color: #182230;
  font: inherit;
  font-size: 14px;
  outline: none;
}
.distill-field input:focus {
  border-color: #667085;
  box-shadow: 0 0 0 3px rgb(102 112 133 / 0.1);
}
.distill-types {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 18px;
}
.distill-types button {
  display: flex;
  min-height: 112px;
  flex-direction: column;
  gap: 7px;
  padding: 15px;
  border: 1px solid #e4e7ec;
  border-radius: 13px;
  background: #fff;
  color: #475467;
  cursor: pointer;
  font: inherit;
  text-align: left;
  transition: border-color 0.2s, background 0.2s, box-shadow 0.2s;
}
.distill-types button strong {
  color: #182230;
  font-size: 14px;
}
.distill-types button span {
  font-size: 11px;
  line-height: 1.6;
}
.distill-types button.active {
  border-color: #111318;
  background: #f8fafc;
  box-shadow: 0 0 0 2px rgb(17 19 24 / 0.08);
}
.distill-actions {
  display: flex;
  justify-content: flex-end;
  gap: 9px;
  margin-top: 22px;
}
.distill-actions button {
  min-height: 40px;
  padding: 0 18px;
  border-radius: 11px;
  cursor: pointer;
  font: inherit;
  font-size: 13px;
  font-weight: 800;
}
.distill-actions button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}
.distill-cancel {
  border: 1px solid #d0d5dd;
  background: #fff;
  color: #475467;
}
.distill-submit {
  border: 0;
  background: #111318;
  color: #fff;
}
@keyframes distill-in {
  from {
    opacity: 0;
    transform: translateY(12px) scale(0.98);
  }
}
@media (max-width: 520px) {
  .distill-dialog {
    padding: 24px 18px 20px;
  }
  .distill-types {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .distill-dialog {
    animation: none;
  }
}
</style>
