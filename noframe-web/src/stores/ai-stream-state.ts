/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type { AiMessage } from '../shared/types/ai';

/**
 * Push a turn and return the value read back from the reactive messages array.
 * Vue wraps array members lazily, so streaming code must mutate this proxy
 * rather than the raw object that was passed to `push`.
 */
export const appendConversationTurn = (
  messages: AiMessage[],
  userMessage: AiMessage,
  assistantMessage: AiMessage,
): AiMessage => {
  messages.push(userMessage, assistantMessage);
  return messages[messages.length - 1];
};
