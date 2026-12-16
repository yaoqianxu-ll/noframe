<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue';
import { PenLine, Trash2, X } from 'lucide-vue-next';
import { AI_CONVERSATION_TITLE_MAX_LENGTH, clampConversationTitle } from '@/modules/ai/utils/conversation-title';

const props = withDefaults(defineProps<{
  open: boolean;
  mode: 'rename' | 'delete';
  title?: string;
  loading?: boolean;
  error?: string;
}>(), {
  title: '',
  loading: false,
  error: '',
});

const emit = defineEmits<{
  close: [];
  confirm: [title?: string];
}>();

const draftTitle = ref('');
const touched = ref(false);
const inputRef = ref<HTMLInputElement | null>(null);
const cancelRef = ref<HTMLButtonElement | null>(null);

const maxTitleLength = AI_CONVERSATION_TITLE_MAX_LENGTH;
const cleanTitle = computed(() => draftTitle.value.replace(/\s+/g, ' ').trim());
const localError = computed(() => {
  if (props.mode !== 'rename') return '';
  if (touched.value && !cleanTitle.value) return '对话标题不能为空';
  if (cleanTitle.value.length > maxTitleLength) return `对话标题最多 ${maxTitleLength} 个字`;
  return '';
});
const errorText = computed(() => localError.value || props.error || '');

const focusPrimaryControl = () => {
  void nextTick(() => {
    if (props.mode === 'rename') {
      inputRef.value?.focus();
      inputRef.value?.select();
    } else {
      cancelRef.value?.focus();
    }
  });
};

watch(
  () => [props.open, props.mode],
  ([open]) => {
    if (!open) return;
    draftTitle.value = clampConversationTitle(props.title);
    touched.value = false;
    focusPrimaryControl();
  },
  { immediate: true },
);

const requestClose = () => {
  if (props.loading) return;
  emit('close');
};

const submitRename = () => {
  touched.value = true;
  if (props.loading || !cleanTitle.value || cleanTitle.value.length > maxTitleLength) return;
  emit('confirm', cleanTitle.value);
};

const confirmDelete = () => {
  if (props.loading) return;
  emit('confirm');
};
</script>

<template>
  <Teleport to="body">
    <Transition name="conv-dialog">
      <div
        v-if="open"
        class="conv-dialog"
        role="presentation"
        @click.self="requestClose"
        @keydown.esc.window="requestClose"
      >
        <section
          class="conv-dialog__card"
          role="dialog"
          aria-modal="true"
          aria-labelledby="ai-conversation-dialog-title"
          aria-describedby="ai-conversation-dialog-desc"
        >
          <button
            class="conv-dialog__close"
            type="button"
            aria-label="关闭"
            title="关闭"
            :disabled="loading"
            @click="requestClose"
          >
            <X :size="18" :stroke-width="2.2" />
          </button>

          <span class="conv-dialog__icon" :class="{ 'conv-dialog__icon--danger': mode === 'delete' }" aria-hidden="true">
            <PenLine v-if="mode === 'rename'" :size="20" :stroke-width="2" />
            <Trash2 v-else :size="20" :stroke-width="2" />
          </span>
          <span class="conv-dialog__eyebrow">
            {{ mode === 'rename' ? 'RENAME CONVERSATION' : 'DELETE CONVERSATION' }}
          </span>
          <h2 id="ai-conversation-dialog-title" class="conv-dialog__title">
            {{ mode === 'rename' ? '重命名这段对话' : '删除这段对话' }}
          </h2>
          <p id="ai-conversation-dialog-desc" class="conv-dialog__desc">
            {{
              mode === 'rename'
                ? '换一个更容易识别的名字，方便以后在历史记录里快速找到它。'
                : '删除后不可恢复，这段对话里的全部消息都会一并移除。'
            }}
          </p>

          <form v-if="mode === 'rename'" class="conv-dialog__form" @submit.prevent="submitRename">
            <label class="conv-dialog__field">
              <span>对话标题</span>
              <div class="conv-dialog__input" :class="{ 'conv-dialog__input--error': Boolean(errorText) }">
                <input
                  ref="inputRef"
                  v-model="draftTitle"
                  type="text"
                  :maxlength="maxTitleLength"
                  placeholder="输入新的对话标题"
                  autocomplete="off"
                  :disabled="loading"
                  @input="touched = true"
                />
                <em>{{ draftTitle.length }}/{{ maxTitleLength }}</em>
              </div>
            </label>
            <p v-if="errorText" class="conv-dialog__error" role="alert">{{ errorText }}</p>
            <div class="conv-dialog__actions">
              <button type="button" class="conv-dialog__ghost" :disabled="loading" @click="requestClose">取消</button>
              <button type="submit" class="conv-dialog__primary" :disabled="loading || !cleanTitle || cleanTitle.length > maxTitleLength">
                {{ loading ? '保存中…' : '保存' }}
              </button>
            </div>
          </form>

          <div v-else class="conv-dialog__delete">
            <p v-if="title" class="conv-dialog__target" :title="title">{{ title }}</p>
            <p v-if="errorText" class="conv-dialog__error" role="alert">{{ errorText }}</p>
            <div class="conv-dialog__actions">
              <button ref="cancelRef" type="button" class="conv-dialog__ghost" :disabled="loading" @click="requestClose">取消</button>
              <button
                type="button"
                class="conv-dialog__primary conv-dialog__primary--danger"
                :disabled="loading"
                @click="confirmDelete"
              >
                {{ loading ? '删除中…' : '删除对话' }}
              </button>
            </div>
          </div>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.conv-dialog {
  position: fixed;
  inset: 0;
  z-index: 1210;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgb(24 24 27 / 0.42);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}

.conv-dialog__card {
  position: relative;
  width: min(430px, 100%);
  padding: 28px 28px 22px;
  border: 1px solid #e4e4e7;
  border-radius: 20px;
  background: #fff;
  color: #18181b;
  box-shadow: 0 24px 80px rgb(24 24 27 / 0.22);
}

.conv-dialog__close {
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

.conv-dialog__close:hover:not(:disabled) {
  background: #f4f4f5;
  color: #18181b;
}

.conv-dialog__close:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.conv-dialog__icon {
  display: grid;
  width: 44px;
  height: 44px;
  margin-bottom: 16px;
  place-items: center;
  border-radius: 14px;
  background: #f4f4f5;
  color: #18181b;
}

.conv-dialog__icon--danger {
  background: #fef2f2;
  color: #dc2626;
}

.conv-dialog__eyebrow {
  display: block;
  color: #a1a1aa;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.16em;
}

.conv-dialog__title {
  margin: 8px 0 0;
  font-size: 20px;
  font-weight: 650;
  letter-spacing: 0.01em;
  line-height: 1.3;
}

.conv-dialog__desc {
  margin: 10px 0 0;
  color: #71717a;
  font-size: 13px;
  line-height: 1.7;
}

.conv-dialog__form {
  margin-top: 20px;
}

.conv-dialog__field {
  display: grid;
  gap: 8px;
  color: #52525b;
  font-size: 12px;
  font-weight: 650;
}

.conv-dialog__input {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  border: 1px solid #d4d4d8;
  border-radius: 12px;
  background: #fff;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.conv-dialog__input:focus-within {
  border-color: #18181b;
  box-shadow: 0 0 0 3px rgb(24 24 27 / 0.08);
}

.conv-dialog__input--error {
  border-color: #dc2626;
}

.conv-dialog__input--error:focus-within {
  border-color: #dc2626;
  box-shadow: 0 0 0 3px rgb(220 38 38 / 0.12);
}

.conv-dialog__input input {
  flex: 1;
  min-width: 0;
  height: 44px;
  padding: 0;
  border: 0;
  outline: none;
  background: transparent;
  color: #18181b;
  font: inherit;
  font-size: 14px;
  font-weight: 400;
}

.conv-dialog__input input::placeholder {
  color: #a1a1aa;
}

.conv-dialog__input em {
  flex: none;
  color: #a1a1aa;
  font-size: 11px;
  font-style: normal;
  font-weight: 500;
  font-variant-numeric: tabular-nums;
}

.conv-dialog__target {
  margin: 16px 0 0;
  padding: 10px 12px;
  overflow: hidden;
  border: 1px solid #f4f4f5;
  border-radius: 10px;
  background: #fafafa;
  color: #3f3f46;
  font-size: 13px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-dialog__error {
  margin: 8px 0 0;
  color: #dc2626;
  font-size: 12px;
  line-height: 1.5;
}

.conv-dialog__actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}

.conv-dialog__ghost,
.conv-dialog__primary {
  min-height: 40px;
  padding: 0 18px;
  border-radius: 12px;
  cursor: pointer;
  font-family: inherit;
  font-size: 14px;
  font-weight: 600;
  transition: background-color 0.18s ease, border-color 0.18s ease, opacity 0.18s ease;
}

.conv-dialog__ghost {
  border: 1px solid #e4e4e7;
  background: #fff;
  color: #3f3f46;
}

.conv-dialog__ghost:hover:not(:disabled) {
  border-color: #d4d4d8;
  background: #fafafa;
}

.conv-dialog__primary {
  border: 1px solid #18181b;
  background: #18181b;
  color: #fafafa;
}

.conv-dialog__primary:hover:not(:disabled) {
  border-color: #27272a;
  background: #27272a;
}

.conv-dialog__primary--danger {
  border-color: #dc2626;
  background: #dc2626;
}

.conv-dialog__primary--danger:hover:not(:disabled) {
  border-color: #b91c1c;
  background: #b91c1c;
}

.conv-dialog__ghost:disabled,
.conv-dialog__primary:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.conv-dialog__close:focus-visible,
.conv-dialog__ghost:focus-visible,
.conv-dialog__primary:focus-visible {
  outline: 2px solid #a1a1aa;
  outline-offset: 2px;
}

.conv-dialog-enter-active,
.conv-dialog-leave-active {
  transition: opacity 0.18s ease;
}

.conv-dialog-enter-active .conv-dialog__card,
.conv-dialog-leave-active .conv-dialog__card {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.18s ease;
}

.conv-dialog-enter-from,
.conv-dialog-leave-to {
  opacity: 0;
}

.conv-dialog-enter-from .conv-dialog__card,
.conv-dialog-leave-to .conv-dialog__card {
  opacity: 0;
  transform: translateY(12px) scale(0.97);
}

@media (prefers-reduced-motion: reduce) {
  .conv-dialog-enter-active,
  .conv-dialog-leave-active,
  .conv-dialog-enter-active .conv-dialog__card,
  .conv-dialog-leave-active .conv-dialog__card {
    transition: none;
  }
}

@media (max-width: 480px) {
  .conv-dialog {
    padding: 18px;
  }

  .conv-dialog__card {
    padding: 24px 20px 18px;
  }

  .conv-dialog__actions > * {
    flex: 1;
  }
}
</style>
