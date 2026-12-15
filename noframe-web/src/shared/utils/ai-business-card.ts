/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type {
  AiBusinessCard,
  AiBusinessCardData,
  AiBusinessCardMeta,
  AiBusinessCardType,
  AiBusinessResource,
  AiCardAction,
  AiMessageBlock,
  AiMessageBlockStatus,
} from '@/shared/types/ai';

/**
 * Runtime validation for the business-card protocol. The server owns
 * normalization and redaction; this layer only refuses anything that would let
 * a malformed or unknown payload reach a renderer or produce a bogus route.
 */

const CARD_TYPES: AiBusinessCardType[] = [
  'video',
  'live',
  'assessment',
  'activity',
  'product',
  'course',
  'post',
  'consultant',
];

const asRecord = (value: unknown): Record<string, unknown> => (
  value && typeof value === 'object' && !Array.isArray(value) ? (value as Record<string, unknown>) : {}
);

const asString = (value: unknown) => (typeof value === 'string' || typeof value === 'number' ? String(value).trim() : '');

const asStringList = (value: unknown) => (
  Array.isArray(value) ? value.map(asString).filter(Boolean).slice(0, 6) : undefined
);

/** Cover images must be plain http(s) or a site-relative path, never a script URL. */
const safeImageUrl = (value: unknown) => {
  const url = asString(value);
  if (!url || /\s/.test(url)) return undefined;
  if (/^https?:\/\//i.test(url)) return url;
  if (url.startsWith('/') && !url.startsWith('//')) return url;
  return undefined;
};

const normalizeMeta = (value: unknown): AiBusinessCardMeta[] | undefined => {
  if (!Array.isArray(value)) return undefined;
  const items = value
    .map((entry) => {
      const record = asRecord(entry);
      const label = asString(record.label);
      const text = asString(record.value);
      return label && text ? { label, value: text } : null;
    })
    .filter((item): item is AiBusinessCardMeta => Boolean(item))
    .slice(0, 6);
  return items.length ? items : undefined;
};

const normalizeImageList = (value: unknown): string[] | undefined => {
  if (!Array.isArray(value)) return undefined;
  const items = value
    .map(safeImageUrl)
    .filter((item): item is string => Boolean(item))
    .slice(0, 3);
  return items.length ? items : undefined;
};

export const normalizeBusinessResource = (value: unknown): AiBusinessResource | null => {
  const record = asRecord(value);
  const kind = asString(record.kind);
  switch (kind) {
    case 'course': {
      const courseId = asString(record.courseId);
      return courseId ? { kind, courseId } : null;
    }
    case 'video': {
      // A video without its course cannot reach a playable detail page, so the
      // card is rejected rather than linking somewhere the user cannot use.
      const videoId = asString(record.videoId);
      const courseId = asString(record.courseId);
      return videoId && courseId ? { kind, videoId, courseId } : null;
    }
    case 'live': {
      const liveId = asString(record.liveId);
      return liveId ? { kind, liveId } : null;
    }
    case 'post': {
      const postNo = asString(record.postNo);
      return postNo ? { kind, postNo } : null;
    }
    case 'consultant': {
      const consultantId = asString(record.consultantId);
      return consultantId ? { kind, consultantId } : null;
    }
    case 'activity': {
      const activityId = asString(record.activityId);
      const scope = asString(record.activityScope);
      if (!activityId) return null;
      return { kind, activityId, activityScope: scope === 'community' ? 'community' : 'platform' };
    }
    case 'product': {
      const productId = asString(record.productId);
      return productId ? { kind, productId } : null;
    }
    case 'assessment_task': {
      const taskId = asString(record.taskId);
      return taskId ? { kind, taskId } : null;
    }
    default:
      return null;
  }
};

/** Only whitelisted intents survive. Targets are never accepted from the wire. */
const normalizeAction = (value: unknown, resource: AiBusinessResource): AiCardAction | null => {
  const record = asRecord(value);
  const type = asString(record.type);
  const label = asString(record.label);
  if (type === 'open_detail') return { type, label: label || '查看详情' };
  if (type === 'start_assessment' && resource.kind === 'assessment_task') {
    return { type, label: label || '开始测评' };
  }
  return null;
};

const normalizeCardData = (value: unknown): AiBusinessCardData | null => {
  const record = asRecord(value);
  const title = asString(record.title);
  if (!title) return null;
  return {
    title,
    coverUrl: safeImageUrl(record.coverUrl),
    authorName: asString(record.authorName) || undefined,
    authorAvatarUrl: safeImageUrl(record.authorAvatarUrl ?? record.authorAvatar),
    authorTitle: asString(record.authorTitle) || undefined,
    summary: asString(record.summary) || undefined,
    images: normalizeImageList(record.images ?? record.imageUrls),
    labels: asStringList(record.labels),
    statusText: asString(record.statusText) || undefined,
    meta: normalizeMeta(record.meta),
  };
};

export const normalizeBusinessCard = (value: unknown): AiBusinessCard | null => {
  const record = asRecord(value);
  if (asString(record.schemaVersion) !== '1') return null;
  const cardType = asString(record.cardType) as AiBusinessCardType;
  if (!CARD_TYPES.includes(cardType)) return null;
  const resource = normalizeBusinessResource(record.resource);
  if (!resource) return null;
  const data = normalizeCardData(record.data);
  if (!data) return null;

  const actions = (Array.isArray(record.actions) ? record.actions : [])
    .map((item) => normalizeAction(item, resource))
    .filter((item): item is AiCardAction => Boolean(item))
    .slice(0, 3);

  return {
    schemaVersion: '1',
    cardType,
    resource,
    source: asString(record.source) || undefined,
    data,
    actions: actions.length ? actions : [{ type: 'open_detail', label: '查看详情' }],
  };
};

const normalizeBlockStatus = (value: unknown): AiMessageBlockStatus | undefined => {
  const status = asString(value);
  return status === 'streaming' || status === 'complete' || status === 'error' ? status : undefined;
};

/**
 * Accepts a block descriptor from any of the block.* events. A card that fails
 * validation is downgraded to a text block instead of dropping the segment, so
 * the user still sees what the Agent found.
 */
export const normalizeMessageBlock = (value: unknown): AiMessageBlock | null => {
  const record = asRecord(value);
  const id = asString(record.id ?? record.blockId ?? record.block_id);
  if (!id) return null;
  const rawType = asString(record.type);
  const status = normalizeBlockStatus(record.status);
  const fallbackText = asString(record.fallbackText ?? record.fallback_text) || undefined;

  if (rawType === 'business_card') {
    const card = normalizeBusinessCard(record.card);
    if (!card) {
      // Incomplete during streaming is expected; a finished-but-invalid card is
      // an error so the renderer can show the fallback instead of a skeleton.
      return {
        id,
        type: 'business_card',
        status: status === 'streaming' ? 'streaming' : 'error',
        fallbackText,
      };
    }
    return { id, type: 'business_card', status: status ?? 'complete', card, fallbackText };
  }

  const content = typeof record.content === 'string' ? record.content : '';
  return { id, type: 'markdown', status: status ?? 'complete', content };
};

/**
 * Insert or merge a block into a message, keyed by block id. Markdown deltas
 * append; card payloads replace, since a card is only rendered once complete.
 */
export const upsertMessageBlock = (blocks: AiMessageBlock[], incoming: AiMessageBlock, delta = '') => {
  const existing = blocks.find((block) => block.id === incoming.id);
  if (!existing) {
    const created: AiMessageBlock = { ...incoming };
    if (delta && created.type === 'markdown') created.content = `${created.content ?? ''}${delta}`;
    blocks.push(created);
    return blocks[blocks.length - 1];
  }

  if (incoming.type === 'markdown') {
    if (delta) existing.content = `${existing.content ?? ''}${delta}`;
    else if (typeof incoming.content === 'string' && incoming.content) existing.content = incoming.content;
  } else if (incoming.card) {
    existing.card = incoming.card;
  }
  if (incoming.fallbackText) existing.fallbackText = incoming.fallbackText;
  if (incoming.status) existing.status = incoming.status;
  return existing;
};

/** Plain-text projection used for the `content` fallback and history previews. */
export const blocksToPlainText = (blocks: AiMessageBlock[]) => blocks
  .map((block) => (block.type === 'markdown' ? block.content ?? '' : block.card?.data.title ?? block.fallbackText ?? ''))
  .filter(Boolean)
  .join('\n\n');
