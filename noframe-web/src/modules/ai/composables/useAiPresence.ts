import { computed } from 'vue'
import { useAiStore } from '@/stores/ai.store'

export type AiPresenceState = 'idle' | 'thinking' | 'speaking'

/**
 * 数字人状态由真实对话流驱动：空闲 / 思考 / 说话。
 */
export function useAiPresence() {
  const aiStore = useAiStore()
  const streamingMessage = computed(() => (
    [...(aiStore.payload?.messages ?? [])]
      .reverse()
      .find((message) => message.role === 'assistant' && message.status === 'streaming')
  ))
  const presence = computed<AiPresenceState>(() => {
    if (!aiStore.sending && !streamingMessage.value) return 'idle'
    if (streamingMessage.value?.content?.trim()) return 'speaking'
    return 'thinking'
  })
  const presenceLabel = computed(() => {
    if (presence.value === 'thinking') return '思考中'
    if (presence.value === 'speaking') return '正在回答'
    return '在线待机'
  })
  return {
    presence,
    presenceLabel,
  }
}
