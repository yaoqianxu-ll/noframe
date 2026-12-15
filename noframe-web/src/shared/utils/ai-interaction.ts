/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type {
  AiInteractionField,
  AiInteractionFieldType,
  AiInteractionOption,
  AiInteractionPresentation,
  AiInteractionRequest,
  AiInteractionStatus,
  AiInteractionResponse,
  AiInteractionType,
} from '@/shared/types/ai';

type RecordLike = Record<string, unknown>;

const recordOf = (value: unknown): RecordLike => (
  value && typeof value === 'object' && !Array.isArray(value) ? value as RecordLike : {}
);

const textOf = (value: unknown) => typeof value === 'string' || typeof value === 'number' ? String(value) : '';

const normalizeStatus = (value: unknown): AiInteractionStatus => {
  const status = textOf(value).toLowerCase();
  if (['submitted', 'complete', 'completed', 'success'].includes(status)) return 'submitted';
  if (['cancelled', 'canceled'].includes(status)) return 'cancelled';
  if (['expired', 'timeout'].includes(status)) return 'expired';
  if (['error', 'failed'].includes(status)) return 'error';
  return 'pending';
};

const normalizeType = (value: unknown): AiInteractionType => {
  const type = textOf(value).toLowerCase().replace(/[-\s]+/g, '_');
  if (['confirm', 'confirmation', 'approval', 'approve'].includes(type)) return 'confirm';
  if (['multi_select', 'multiselect', 'checkbox', 'checkboxes'].includes(type)) return 'multi_select';
  if (['input', 'text', 'textarea', 'question'].includes(type)) return 'input';
  if (['form', 'fields', 'dynamic_form'].includes(type)) return 'form';
  if (['tabs', 'tab', 'tab_select'].includes(type)) return 'tabs';
  return 'single_select';
};

const normalizeOption = (value: unknown, index: number): AiInteractionOption | null => {
  if (typeof value === 'string' || typeof value === 'number') {
    const text = String(value);
    return { id: text || `option-${index + 1}`, label: text, value };
  }
  const item = recordOf(value);
  const label = textOf(item.label ?? item.title ?? item.name ?? item.text ?? item.value).trim();
  if (!label) return null;
  const id = textOf(item.id ?? item.key ?? item.value).trim() || `option-${index + 1}`;
  return {
    id,
    label,
    value: item.value ?? id,
    description: textOf(item.description ?? item.desc ?? item.subtitle) || undefined,
    disabled: item.disabled === true,
    badge: textOf(item.badge ?? item.tag) || undefined,
    meta: recordOf(item.meta),
  };
};

const normalizeFieldType = (value: unknown): AiInteractionFieldType => {
  const type = textOf(value).toLowerCase().replace(/[-\s]+/g, '_');
  if (['textarea', 'long_text', 'multiline'].includes(type)) return 'textarea';
  if (['number', 'numeric'].includes(type)) return 'number';
  if (['date', 'datetime', 'date_time'].includes(type)) return 'date';
  if (['select', 'dropdown', 'single_select'].includes(type)) return 'select';
  if (['radio', 'radios'].includes(type)) return 'radio';
  if (['checkbox', 'checkboxes', 'multi_select'].includes(type)) return 'checkbox';
  return 'text';
};

const normalizeField = (value: unknown, index: number): AiInteractionField | null => {
  const item = recordOf(value);
  const id = textOf(item.id ?? item.key ?? item.name).trim() || `field-${index + 1}`;
  const label = textOf(item.label ?? item.title ?? item.name ?? id).trim();
  if (!label) return null;
  const rawOptions = Array.isArray(item.options) ? item.options : Array.isArray(item.choices) ? item.choices : [];
  return {
    id,
    label,
    type: normalizeFieldType(item.type ?? item.component ?? item.kind),
    description: textOf(item.description ?? item.desc) || undefined,
    placeholder: textOf(item.placeholder) || undefined,
    required: item.required === true,
    defaultValue: item.defaultValue ?? item.default ?? item.value,
    value: item.value,
    options: rawOptions.map(normalizeOption).filter((option): option is AiInteractionOption => Boolean(option)),
    min: typeof item.min === 'number' ? item.min : undefined,
    max: typeof item.max === 'number' ? item.max : undefined,
    maxLength: typeof item.maxLength === 'number' ? item.maxLength : undefined,
  };
};

/** Normalizes server events from different Agent runtimes into one UI contract. */
export const normalizeAiInteraction = (value: unknown, fallbackId?: string): AiInteractionRequest | null => {
  const source = recordOf(value);
  const nested = recordOf(source.interaction ?? source.request ?? source.prompt ?? source.data);
  const item = Object.keys(nested).length ? { ...source, ...nested } : source;
  const id = textOf(item.id ?? item.interactionId ?? item.interaction_id ?? item.requestId ?? item.request_id).trim() || fallbackId;
  if (!id) return null;

  const rawOptions = Array.isArray(item.options)
    ? item.options
    : Array.isArray(item.choices)
      ? item.choices
      : Array.isArray(item.items)
        ? item.items
        : [];
  const rawFields = Array.isArray(item.fields)
    ? item.fields
    : Array.isArray(item.form)
      ? item.form
      : Array.isArray(item.inputs)
        ? item.inputs
        : [];
  const type = normalizeType(item.type ?? item.mode ?? item.component);
  const options = rawOptions.map(normalizeOption).filter((option): option is AiInteractionOption => Boolean(option));
  const fields = rawFields.map(normalizeField).filter((field): field is AiInteractionField => Boolean(field));
  const rawPresentation = textOf(item.presentation ?? item.display ?? item.layout).toLowerCase().replace(/[-\s]+/g, '_');
  const presentation = ['bottom', 'sheet', 'bottomsheet'].includes(rawPresentation) ? 'bottom_sheet' : rawPresentation;

  return {
    id,
    type,
    title: textOf(item.title ?? item.heading ?? item.label ?? item.question ?? '请确认下一步').trim() || '请确认下一步',
    question: textOf(item.question ?? item.prompt ?? item.message) || undefined,
    description: textOf(item.description ?? item.desc ?? item.helpText) || undefined,
    options: options.length ? options : undefined,
    fields: fields.length ? fields : undefined,
    presentation: ['modal', 'drawer', 'bottom_sheet'].includes(presentation)
      ? presentation as AiInteractionPresentation
      : 'bottom_sheet',
    submitLabel: textOf(item.submitLabel ?? item.confirmLabel ?? item.submit_text) || undefined,
    cancelLabel: textOf(item.cancelLabel ?? item.rejectLabel ?? item.cancel_text) || undefined,
    required: item.required !== false,
    taskId: textOf(item.taskId ?? item.task_id) || undefined,
    conversationId: textOf(item.conversationId ?? item.conversation_id) || undefined,
    expiresAt: typeof item.expiresAt === 'string' || typeof item.expiresAt === 'number' ? item.expiresAt : undefined,
    status: normalizeStatus(item.status),
    metadata: recordOf(item.metadata),
  };
};

export const interactionResponsePayload = (request: AiInteractionRequest, value: unknown, action: AiInteractionResponse['action'] = 'submit'): AiInteractionResponse => ({
  interactionId: request.id,
  value,
  action,
  taskId: request.taskId,
  conversationId: request.conversationId,
});

export const isPendingInteraction = (request: AiInteractionRequest) => request.status === undefined || request.status === 'pending';
