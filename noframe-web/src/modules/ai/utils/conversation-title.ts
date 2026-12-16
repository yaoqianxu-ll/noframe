export const AI_CONVERSATION_TITLE_MAX_LENGTH = 15;

export const clampConversationTitle = (value: string) =>
  value.replace(/\s+/g, ' ').trim().slice(0, AI_CONVERSATION_TITLE_MAX_LENGTH);
