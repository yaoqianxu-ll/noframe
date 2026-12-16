/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

export interface AiPersona {
  name: string;
  title: string;
  portrait: string;
  status: string;
  description: string;
}

export interface AiCapability {
  key: string;
  title: string;
  desc: string;
}

export interface AiSuggestion {
  id: string | number;
  label: string;
  prompt: string;
}

export type AiMessageStatus = 'pending' | 'streaming' | 'waiting' | 'complete' | 'error' | 'cancelled';

export type AiProcessKind = 'reasoning' | 'tool' | 'retrieval' | 'routing' | 'vision' | 'citation' | 'recommendation' | 'system';

export type AiProcessStatus = 'pending' | 'running' | 'complete' | 'error';

/** A safe, user-facing summary of an agent step. Raw chain-of-thought is never required here. */
export interface AiProcessStep {
  id: string;
  kind: AiProcessKind;
  title: string;
  status: AiProcessStatus;
  detail?: string;
  input?: unknown;
  output?: unknown;
  startedAt?: number;
  endedAt?: number;
  durationMs?: number;
}

export interface AiCitation {
  id?: string;
  title: string;
  url?: string;
  snippet?: string;
  source?: string;
  score?: number;
}

export interface AiRecommendation {
  id?: string | number;
  label: string;
  prompt: string;
  reason?: string;
}

export interface AiSkillShortcut extends AiSkill {
  command?: string;
  installed?: boolean;
  keyword?: string;
}

export interface AiAskOptions {
  thinking?: boolean;
  skill?: {
    selectedSkill?: AiSkillShortcut | null;
    skillQuery?: string;
  };
}

/**
 * A user-facing pause in an Agent run. The server can emit one of these when
 * the next tool call is ambiguous or needs explicit consent from the user.
 * Keep this contract renderer-friendly so skills do not need to know anything
 * about Vue or a particular client layout.
 */
export type AiInteractionType = 'confirm' | 'single_select' | 'multi_select' | 'input' | 'form' | 'tabs';

export type AiInteractionPresentation = 'inline' | 'modal' | 'drawer' | 'bottom_sheet';

export interface AiInteractionOption {
  id: string;
  label: string;
  value?: unknown;
  description?: string;
  disabled?: boolean;
  badge?: string;
  meta?: Record<string, unknown>;
}

export type AiInteractionFieldType = 'text' | 'textarea' | 'number' | 'date' | 'select' | 'radio' | 'checkbox';

export interface AiInteractionField {
  id: string;
  label: string;
  type?: AiInteractionFieldType;
  description?: string;
  placeholder?: string;
  required?: boolean;
  defaultValue?: unknown;
  value?: unknown;
  options?: AiInteractionOption[];
  min?: number;
  max?: number;
  maxLength?: number;
}

export type AiInteractionStatus = 'pending' | 'submitted' | 'cancelled' | 'expired' | 'error';

export interface AiInteractionRequest {
  id: string;
  type: AiInteractionType;
  title: string;
  question?: string;
  description?: string;
  options?: AiInteractionOption[];
  fields?: AiInteractionField[];
  presentation?: AiInteractionPresentation;
  submitLabel?: string;
  cancelLabel?: string;
  required?: boolean;
  taskId?: string;
  conversationId?: string;
  expiresAt?: string | number;
  status?: AiInteractionStatus;
  response?: AiInteractionResponse;
  error?: string;
  metadata?: Record<string, unknown>;
}

export interface AiInteractionResponse {
  interactionId: string;
  value?: unknown;
  action: 'submit' | 'cancel';
  taskId?: string;
  conversationId?: string;
  metadata?: Record<string, unknown>;
}

/**
 * A business resource the Agent may surface as a card. Each variant carries the
 * identifiers a client actually needs to build its own route, so no platform
 * path or raw URL ever travels inside the message protocol.
 */
export type AiBusinessResource =
  | { kind: 'course'; courseId: string }
  | { kind: 'video'; videoId: string; courseId: string }
  | { kind: 'live'; liveId: string }
  | { kind: 'post'; postNo: string }
  | { kind: 'consultant'; consultantId: string }
  | { kind: 'activity'; activityId: string; activityScope: 'platform' | 'community' }
  | { kind: 'product'; productId: string }
  | { kind: 'assessment_task'; taskId: string };

export type AiBusinessResourceKind = AiBusinessResource['kind'];

/** Intent only. The client resolves the concrete target from its route table. */
export type AiCardAction =
  | { type: 'open_detail'; label: string }
  | { type: 'start_assessment'; label: string };

export type AiBusinessCardType =
  | 'video'
  | 'live'
  | 'assessment'
  | 'activity'
  | 'product'
  | 'course'
  | 'post'
  | 'consultant';

export interface AiBusinessCardMeta {
  label: string;
  value: string;
}

/** Display-only snapshot. Price and access state are still re-checked on the detail page. */
export interface AiBusinessCardData {
  title: string;
  coverUrl?: string;
  authorName?: string;
  authorAvatarUrl?: string;
  authorTitle?: string;
  summary?: string;
  images?: string[];
  labels?: string[];
  statusText?: string;
  priceText?: string;
  originalPriceText?: string;
  meta?: AiBusinessCardMeta[];
}

export interface AiBusinessCard {
  schemaVersion: '1';
  cardType: AiBusinessCardType;
  resource: AiBusinessResource;
  source?: string;
  data: AiBusinessCardData;
  actions?: AiCardAction[];
}

export type AiMessageBlockStatus = 'streaming' | 'complete' | 'error';

/**
 * One renderable segment of an assistant message. Markdown and business cards
 * are interleaved in order, which is what lets a reply mix prose with tappable
 * cards instead of being one Markdown blob.
 */
export interface AiMessageBlock {
  id: string;
  type: 'markdown' | 'business_card';
  status?: AiMessageBlockStatus;
  content?: string;
  card?: AiBusinessCard;
  /** Fallback text shown when a card fails validation or the type is unknown. */
  fallbackText?: string;
}

export interface AiMessage {
  id: string | number;
  role: 'assistant' | 'user';
  content: string;
  time: string;
  /** Preferred render source. `content` stays as the plain-text fallback. */
  blocks?: AiMessageBlock[];
  taskId?: string;
  logId?: string;
  status?: AiMessageStatus;
  process?: AiProcessStep[];
  citations?: AiCitation[];
  recommendations?: AiRecommendation[];
  interactions?: AiInteractionRequest[];
  recommendationHeading?: string;
  imageUrls?: string[];
  model?: string;
  error?: string;
  metadata?: Record<string, unknown>;
}

/** A server-owned conversation entry used by the desktop history rail. */
export interface AiConversationSummary {
  id: string;
  /** Kept for API compatibility with deployments that expose the domain name. */
  conversationId?: string;
  title: string;
  time?: string;
  updatedAt?: string | number;
  taskCount?: number;
}

export type AiMemoryCategory = 'PREFERENCE' | 'AGREEMENT' | 'FACT';

export interface AiMemoryItem {
  id: number;
  category: AiMemoryCategory;
  content: string;
  sourceConversationId?: number | null;
  enabled: boolean;
  lastUsedAt?: string | null;
  createTime?: string;
  updateTime?: string;
}

export interface AiSource {
  id: number;
  title: string;
  desc: string;
  tag: string;
}

export interface AiInsight {
  key: string;
  label: string;
  value: string;
  trend: string;
}

export type AiSkillScope = 'system' | 'user';

export interface AiSkill {
  id: string | number;
  name: string;
  description: string;
  source: string;
  resourceCount: number;
  scope: AiSkillScope;
  deletable: boolean;
  installedAt?: string | number;
}

export interface AiPayload {
  persona: AiPersona;
  capabilities: AiCapability[];
  suggestions: AiSuggestion[];
  messages: AiMessage[];
  sources: AiSource[];
  insights: AiInsight[];
  skills?: AiSkill[];
  skillShortcuts?: AiSkillShortcut[];
  conversationId?: string;
  conversations?: AiConversationSummary[];
  model?: string;
  models?: {
    chat?: string;
    reasoning?: string;
    multimodal?: string;
    vision?: string;
  };
  visionEnabled?: boolean;
  memories?: AiMemoryItem[];
  memoryEnabled?: boolean;
  metadata?: Record<string, unknown>;
}
