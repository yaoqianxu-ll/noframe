import { reactive } from 'vue'

export type ToastType = 'success' | 'error' | 'info'

export interface ToastItem {
  id: number
  message: string
  type: ToastType
}

const toasts = reactive<ToastItem[]>([])
let sequence = 0

function remove(id: number) {
  const index = toasts.findIndex((item) => item.id === id)
  if (index >= 0) toasts.splice(index, 1)
}

function show(message: string, type: ToastType = 'success', duration = 2600) {
  const id = ++sequence
  toasts.push({ id, message, type })
  window.setTimeout(() => remove(id), duration)
}

export function useToast() {
  return {
    toasts,
    show,
    success: (message: string, duration?: number) => show(message, 'success', duration),
    error: (message: string, duration?: number) => show(message, 'error', duration),
    info: (message: string, duration?: number) => show(message, 'info', duration),
  }
}
