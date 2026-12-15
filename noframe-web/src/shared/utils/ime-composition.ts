/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

/**
 * Tracks IME composition independently from the browser's event ordering.
 * Some browsers dispatch compositionend immediately before the Enter keydown
 * that confirms the candidate, so checking only `isComposing` is insufficient.
 */
export const IME_COMPOSITION_END_GRACE_MS = 200;
export const IME_SUBMIT_DELAY_MS = 50;

type CompositionKeyboardEvent = Pick<KeyboardEvent, 'key' | 'isComposing' | 'keyCode'>;

export const createImeCompositionGuard = () => {
  let composing = false;
  let compositionEndedAt = 0;

  const hasRecentCompositionEnd = (now = Date.now()) =>
    compositionEndedAt > 0 && now - compositionEndedAt < IME_COMPOSITION_END_GRACE_MS;

  return {
    start() {
      composing = true;
      compositionEndedAt = 0;
    },

    end(now = Date.now()) {
      composing = false;
      compositionEndedAt = now;
    },

    isComposing() {
      return composing;
    },

    hasRecentCompositionEnd,

    consumeRecentCompositionEnd() {
      compositionEndedAt = 0;
    },

    shouldIgnoreKeydown(event: CompositionKeyboardEvent, now = Date.now()) {
      if (composing || event.isComposing || event.key === 'Process' || event.keyCode === 229) return true;
      if (event.key === 'Enter' && hasRecentCompositionEnd(now)) {
        compositionEndedAt = 0;
        return true;
      }
      return false;
    },
  };
};
