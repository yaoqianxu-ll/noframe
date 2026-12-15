<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';

import type {
  AiInteractionField,
  AiInteractionOption,
  AiInteractionRequest,
} from '@/shared/types/ai';

const props = withDefaults(defineProps<{
  request: AiInteractionRequest;
  disabled?: boolean;
  surface?: 'desktop' | 'mobile';
  surfaceLeft?: string;
  teleport?: boolean;
}>(), {
  disabled: false,
  surface: 'desktop',
  surfaceLeft: '0px',
  teleport: true,
});

const emit = defineEmits<{
  submit: [value: unknown];
  cancel: [];
}>();

const inputValue = ref('');
const selectedValue = ref<string | null>(null);
const selectedValues = ref<string[]>([]);
const fieldValues = reactive<Record<string, unknown>>({});
const validationError = ref('');

const options = computed(() => props.request.options ?? []);
const fields = computed(() => props.request.fields ?? []);
const isSubmitted = computed(() => props.request.status === 'submitted' || props.request.status === 'cancelled');
const isModal = computed(() => props.request.presentation === 'modal');
const isDrawer = computed(() => props.request.presentation === 'drawer');
const isBottomSheet = computed(() => props.request.presentation === 'bottom_sheet');
const shouldTeleport = computed(() => props.teleport && (isModal.value || isDrawer.value || isBottomSheet.value));
const submitLabel = computed(() => props.request.submitLabel || (props.request.type === 'confirm' ? '确认' : '提交'));
const cancelLabel = computed(() => props.request.cancelLabel || '取消');

const optionKey = (option: AiInteractionOption) => option.id;
const optionValue = (option: AiInteractionOption) => option.value ?? option.id;
const optionIsSelected = (option: AiInteractionOption) => selectedValue.value === option.id;

const initialize = (request: AiInteractionRequest) => {
  inputValue.value = typeof request.metadata?.defaultValue === 'string' ? request.metadata.defaultValue : '';
  selectedValue.value = null;
  selectedValues.value = [];
  Object.keys(fieldValues).forEach((key) => delete fieldValues[key]);
  request.fields?.forEach((field) => {
    fieldValues[field.id] = field.value ?? field.defaultValue ?? (field.type === 'checkbox' ? false : '');
  });
};

watch(() => props.request.id, () => initialize(props.request), { immediate: true });

const chooseSingle = (option: AiInteractionOption) => {
  if (option.disabled || props.disabled || isSubmitted.value) return;
  selectedValue.value = option.id;
  validationError.value = '';
};

const toggleMulti = (option: AiInteractionOption) => {
  if (option.disabled || props.disabled || isSubmitted.value) return;
  selectedValues.value = selectedValues.value.includes(option.id)
    ? selectedValues.value.filter((id) => id !== option.id)
    : [...selectedValues.value, option.id];
  validationError.value = '';
};

const setFieldValue = (field: AiInteractionField, value: unknown) => {
  fieldValues[field.id] = value;
  validationError.value = '';
};

const fieldCheckboxSelected = (field: AiInteractionField, option: AiInteractionOption) => {
  const values = fieldValues[field.id];
  return Array.isArray(values) && values.includes(option.value ?? option.id);
};

const toggleFieldCheckbox = (field: AiInteractionField, option: AiInteractionOption) => {
  const value = option.value ?? option.id;
  const values = Array.isArray(fieldValues[field.id]) ? fieldValues[field.id] as unknown[] : [];
  setFieldValue(field, values.includes(value) ? values.filter((item) => item !== value) : [...values, value]);
};

const requiredFieldMissing = (field: AiInteractionField) => {
  const value = fieldValues[field.id];
  if (field.type === 'checkbox') return field.required === true && value !== true && (!Array.isArray(value) || value.length === 0);
  return field.required === true && (value === undefined || value === null || String(value).trim() === '');
};

const submit = () => {
  if (props.disabled || isSubmitted.value) return;
  let value: unknown;
  if (props.request.type === 'confirm') {
    value = true;
  } else if (props.request.type === 'single_select' || props.request.type === 'tabs') {
    const selected = options.value.find((option) => option.id === selectedValue.value);
    if (!selected && props.request.required !== false) {
      validationError.value = '请选择一项后继续';
      return;
    }
    value = selected ? optionValue(selected) : null;
  } else if (props.request.type === 'multi_select') {
    if (!selectedValues.value.length && props.request.required !== false) {
      validationError.value = '至少选择一项后继续';
      return;
    }
    value = selectedValues.value.map((id) => {
      const option = options.value.find((item) => item.id === id);
      return option ? optionValue(option) : id;
    });
  } else if (props.request.type === 'input') {
    if (!inputValue.value.trim() && props.request.required !== false) {
      validationError.value = '请填写后继续';
      return;
    }
    value = inputValue.value.trim();
  } else {
    const missing = fields.value.find(requiredFieldMissing);
    if (missing) {
      validationError.value = `请填写“${missing.label}”`;
      return;
    }
    value = { ...fieldValues };
  }
  validationError.value = '';
  emit('submit', value);
};

const cancel = () => {
  if (props.disabled || isSubmitted.value) return;
  emit('cancel');
};
</script>

<template>
  <Teleport :disabled="!shouldTeleport" to="body">
    <div
      class="agent-interaction-layer"
      :style="{ '--agent-surface-left': surfaceLeft }"
      :class="{
        [`agent-interaction-layer--${surface}`]: surface,
        'agent-interaction-layer--modal': isModal,
        'agent-interaction-layer--drawer': isDrawer,
        'agent-interaction-layer--bottom-sheet': isBottomSheet,
      }"
      role="presentation"
      @click.self="cancel"
    >
      <article
        class="agent-interaction"
        :class="{
          'agent-interaction--modal': isModal,
          'agent-interaction--drawer': isDrawer,
          'agent-interaction--bottom-sheet': isBottomSheet,
          'agent-interaction--submitted': isSubmitted,
        }"
        role="dialog"
        :aria-modal="isModal ? 'true' : undefined"
        :aria-label="request.title"
      >
        <header class="agent-interaction__header">
          <div>
            <span class="agent-interaction__eyebrow">需要你的确认</span>
            <h3>{{ request.title }}</h3>
          </div>
          <button v-if="!isSubmitted" class="agent-interaction__close" type="button" aria-label="关闭" @click="cancel">×</button>
        </header>

        <p v-if="request.question || request.description" class="agent-interaction__description">
          {{ request.question || request.description }}
        </p>

        <div v-if="request.type === 'confirm'" class="agent-interaction__confirm-copy">
          <span>Agent 已暂停，确认后将继续执行当前任务。</span>
        </div>

        <div v-else-if="request.type === 'single_select'" class="agent-interaction__options" role="radiogroup" :aria-label="request.title">
          <button
            v-for="option in options"
            :key="optionKey(option)"
            class="agent-interaction__option"
            :class="{ 'agent-interaction__option--selected': optionIsSelected(option) }"
            type="button"
            role="radio"
            :aria-checked="optionIsSelected(option)"
            :disabled="option.disabled || disabled || isSubmitted"
            @click="chooseSingle(option)"
          >
            <span class="agent-interaction__option-mark" aria-hidden="true" />
            <span class="agent-interaction__option-copy">
              <strong>{{ option.label }}</strong>
              <small v-if="option.description">{{ option.description }}</small>
            </span>
            <em v-if="option.badge">{{ option.badge }}</em>
          </button>
        </div>

        <div v-else-if="request.type === 'tabs'" class="agent-interaction__tabs" role="tablist" :aria-label="request.title">
          <button
            v-for="option in options"
            :key="optionKey(option)"
            class="agent-interaction__tab"
            :class="{ 'agent-interaction__tab--active': optionIsSelected(option) }"
            type="button"
            role="tab"
            :aria-selected="optionIsSelected(option)"
            :disabled="option.disabled || disabled || isSubmitted"
            @click="chooseSingle(option)"
          >
            {{ option.label }}
          </button>
        </div>

        <div v-else-if="request.type === 'multi_select'" class="agent-interaction__options" aria-label="多选项">
          <label
            v-for="option in options"
            :key="optionKey(option)"
            class="agent-interaction__option agent-interaction__option--checkbox"
            :class="{ 'agent-interaction__option--selected': selectedValues.includes(option.id) }"
          >
            <input
              type="checkbox"
              :value="option.id"
              :checked="selectedValues.includes(option.id)"
              :disabled="option.disabled || disabled || isSubmitted"
              @change="toggleMulti(option)"
            />
            <span class="agent-interaction__option-copy">
              <strong>{{ option.label }}</strong>
              <small v-if="option.description">{{ option.description }}</small>
            </span>
            <em v-if="option.badge">{{ option.badge }}</em>
          </label>
        </div>

        <div v-else-if="request.type === 'input'" class="agent-interaction__input-wrap">
          <textarea
            v-model="inputValue"
            :maxlength="Number(request.metadata?.maxLength) || undefined"
            :placeholder="String(request.metadata?.placeholder || '请输入你的回答')"
            :disabled="disabled || isSubmitted"
            rows="3"
            @input="validationError = ''"
          />
        </div>

        <div v-else class="agent-interaction__form" :class="{ 'agent-interaction__form--dense': request.type === 'form' }">
          <label v-for="field in fields" :key="field.id" class="agent-interaction__field">
            <span class="agent-interaction__field-label">
              {{ field.label }}<b v-if="field.required">*</b>
            </span>
            <small v-if="field.description">{{ field.description }}</small>
            <select
              v-if="field.type === 'select'"
              :value="String(fieldValues[field.id] ?? '')"
              :disabled="disabled || isSubmitted"
              @change="setFieldValue(field, ($event.target as HTMLSelectElement).value)"
            >
              <option value="" disabled>{{ field.placeholder || '请选择' }}</option>
              <option v-for="option in field.options || []" :key="option.id" :value="String(option.value ?? option.id)" :disabled="option.disabled">
                {{ option.label }}
              </option>
            </select>
            <div v-else-if="field.type === 'radio'" class="agent-interaction__field-options">
              <label v-for="option in field.options || []" :key="option.id" class="agent-interaction__field-option">
                <input type="radio" :name="`interaction-${request.id}-${field.id}`" :value="option.value ?? option.id" :checked="fieldValues[field.id] === (option.value ?? option.id)" :disabled="option.disabled || disabled || isSubmitted" @change="setFieldValue(field, option.value ?? option.id)" />
                {{ option.label }}
              </label>
            </div>
            <div v-else-if="field.type === 'checkbox' && field.options?.length" class="agent-interaction__field-options">
              <label v-for="option in field.options" :key="option.id" class="agent-interaction__field-option">
                <input type="checkbox" :checked="fieldCheckboxSelected(field, option)" :disabled="option.disabled || disabled || isSubmitted" @change="toggleFieldCheckbox(field, option)" />
                {{ option.label }}
              </label>
            </div>
            <textarea v-else-if="field.type === 'textarea'" :value="String(fieldValues[field.id] ?? '')" :placeholder="field.placeholder" :maxlength="field.maxLength" :disabled="disabled || isSubmitted" rows="3" @input="setFieldValue(field, ($event.target as HTMLTextAreaElement).value)" />
            <input v-else :type="field.type === 'number' ? 'number' : field.type === 'date' ? 'date' : 'text'" :value="String(fieldValues[field.id] ?? '')" :placeholder="field.placeholder" :min="field.min" :max="field.max" :maxlength="field.maxLength" :disabled="disabled || isSubmitted" @input="setFieldValue(field, ($event.target as HTMLInputElement).value)" />
          </label>
        </div>

        <p v-if="validationError" class="agent-interaction__error" role="alert">{{ validationError }}</p>
        <p v-if="request.status === 'error' && request.error" class="agent-interaction__error" role="alert">{{ request.error }}</p>

        <footer class="agent-interaction__actions">
          <button v-if="!isSubmitted" class="agent-interaction__cancel" type="button" :disabled="disabled || isSubmitted" @click="cancel">{{ cancelLabel }}</button>
          <button class="agent-interaction__submit" type="button" :disabled="disabled || isSubmitted" @click="submit">
            {{ isSubmitted ? '已提交' : submitLabel }}
          </button>
        </footer>
      </article>
    </div>
  </Teleport>
</template>

<style scoped>
.agent-interaction-layer {
  width: 100%;
}

.agent-interaction-layer--mobile {
  display: none !important;
}

.agent-interaction-layer--modal,
.agent-interaction-layer--drawer {
  position: fixed;
  z-index: 1000;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(15, 23, 42, 0.34);
  backdrop-filter: blur(4px);
}

.agent-interaction-layer--drawer {
  justify-content: flex-end;
  padding: 0;
}

.agent-interaction-layer--bottom-sheet {
  position: fixed;
  z-index: 1000;
  width: auto;
  inset: auto 0 76px var(--agent-surface-left, 0px);
  display: flex;
  justify-content: center;
  padding: 0 20px;
  pointer-events: none;
}

.agent-interaction {
  width: min(100%, 520px);
  padding: 20px;
  border: 1px solid #dbe2ea;
  border-radius: 8px;
  background: #fff;
  color: #18212b;
  box-shadow: 0 18px 48px rgba(27, 37, 50, 0.14);
}

.agent-interaction--modal { max-height: min(760px, calc(100vh - 48px)); overflow: auto; }
.agent-interaction--drawer { width: min(100%, 460px); min-height: 100%; border: 0; border-radius: 8px 0 0 8px; overflow: auto; }
.agent-interaction--bottom-sheet { width: min(100%, 700px); max-height: min(520px, calc(100vh - 132px)); overflow: auto; pointer-events: auto; box-shadow: 0 12px 36px rgba(27, 37, 50, 0.2); }
.agent-interaction--submitted { opacity: 0.74; }

.agent-interaction__header { display: flex; justify-content: space-between; gap: 14px; align-items: flex-start; }
.agent-interaction__eyebrow { display: block; color: #68788a; font-size: 11px; letter-spacing: 0.06em; }
.agent-interaction h3 { margin: 4px 0 0; font-size: 17px; line-height: 1.4; }
.agent-interaction__close { width: 28px; height: 28px; border: 0; border-radius: 5px; background: #f1f4f7; color: #64748b; font-size: 20px; line-height: 1; cursor: pointer; }
.agent-interaction__description { margin: 12px 0 0; color: #526274; font-size: 13px; line-height: 1.65; }
.agent-interaction__confirm-copy { margin-top: 16px; padding: 13px 14px; border-radius: 6px; background: #f4f7fa; color: #526274; font-size: 13px; }
.agent-interaction__options { display: grid; gap: 8px; margin-top: 16px; }
.agent-interaction__option { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 52px; padding: 10px 12px; border: 1px solid #dbe2ea; border-radius: 6px; background: #fff; color: #18212b; text-align: left; cursor: pointer; }
.agent-interaction__option:hover:not(:disabled), .agent-interaction__option--selected { border-color: #6c8fb1; background: #f3f7fb; }
.agent-interaction__option:disabled { cursor: default; opacity: 0.6; }
.agent-interaction__option-mark { flex: 0 0 16px; width: 16px; height: 16px; border: 1px solid #a9b6c4; border-radius: 50%; }
.agent-interaction__option--selected .agent-interaction__option-mark { border: 5px solid #3b668c; }
.agent-interaction__option--checkbox input { accent-color: #3b668c; }
.agent-interaction__option-copy { display: grid; min-width: 0; gap: 2px; }
.agent-interaction__option-copy strong { font-size: 13px; font-weight: 600; }
.agent-interaction__option-copy small { color: #748294; font-size: 12px; line-height: 1.45; }
.agent-interaction__option em { margin-left: auto; color: #70849a; font-size: 11px; font-style: normal; }
.agent-interaction__tabs { display: grid; gap: 8px; margin-top: 16px; }
.agent-interaction__tab { display: flex; align-items: center; width: 100%; min-height: 44px; padding: 0 13px; border: 1px solid #dbe2ea; border-radius: 6px; background: #fff; color: #526274; cursor: pointer; font-size: 13px; text-align: left; }
.agent-interaction__tab:hover:not(:disabled), .agent-interaction__tab--active { border-color: #6c8fb1; background: #f3f7fb; color: #244c6d; }
.agent-interaction__tab:disabled { cursor: default; opacity: 0.6; }
.agent-interaction__input-wrap { margin-top: 16px; }
.agent-interaction textarea, .agent-interaction input, .agent-interaction select { box-sizing: border-box; width: 100%; border: 1px solid #d5dee7; border-radius: 5px; background: #fff; color: #18212b; font: inherit; font-size: 13px; outline: none; }
.agent-interaction textarea { min-height: 78px; padding: 10px; resize: vertical; line-height: 1.55; }
.agent-interaction input, .agent-interaction select { height: 38px; padding: 0 10px; }
.agent-interaction textarea:focus, .agent-interaction input:focus, .agent-interaction select:focus { border-color: #5e84a7; box-shadow: 0 0 0 3px rgba(94, 132, 167, 0.12); }
.agent-interaction__form { display: grid; gap: 14px; margin-top: 16px; }
.agent-interaction__field { display: grid; gap: 6px; }
.agent-interaction__field-label { color: #334456; font-size: 12px; font-weight: 600; }
.agent-interaction__field-label b { margin-left: 3px; color: #bd5d5d; }
.agent-interaction__field > small { color: #7b8997; font-size: 11px; }
.agent-interaction__field-options { display: flex; flex-wrap: wrap; gap: 8px 14px; }
.agent-interaction__field-option { display: inline-flex; align-items: center; gap: 5px; color: #506174; font-size: 12px; }
.agent-interaction__field-option input { width: auto; accent-color: #3b668c; }
.agent-interaction__error { margin: 12px 0 0; color: #b45353; font-size: 12px; }
.agent-interaction__actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 20px; }
.agent-interaction__actions button { min-height: 34px; padding: 0 15px; border-radius: 5px; font: inherit; font-size: 12px; cursor: pointer; }
.agent-interaction__actions button:disabled { cursor: default; opacity: 0.5; }
.agent-interaction__cancel { border: 1px solid #d5dee7; background: #fff; color: #64748b; }
.agent-interaction__submit { border: 1px solid #345d80; background: #345d80; color: #fff; }
@media (max-width: 560px) {
  .agent-interaction-layer--modal { align-items: flex-end; padding: 12px; }
  .agent-interaction--modal { max-height: calc(100vh - 24px); }
  .agent-interaction { padding: 17px; }
  .agent-interaction-layer--bottom-sheet { inset: auto 0 calc(72px + env(safe-area-inset-bottom)) 0; padding: 0 10px; }
  .agent-interaction--bottom-sheet { width: 100%; max-height: min(520px, calc(100svh - 110px)); border-radius: 8px; }
}

@media (max-width: 767px) {
  .agent-interaction-layer--desktop {
    display: none !important;
  }

  .agent-interaction-layer--mobile {
    display: flex !important;
  }
}
</style>
