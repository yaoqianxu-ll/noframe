import { onBeforeUnmount, ref } from 'vue'

export function useCountdown(seconds = 60) {
  const remaining = ref(0)
  let timer: ReturnType<typeof setInterval> | undefined

  function start() {
    remaining.value = seconds
    if (timer) clearInterval(timer)
    timer = setInterval(() => {
      remaining.value -= 1
      if (remaining.value <= 0 && timer) clearInterval(timer)
    }, 1000)
  }

  onBeforeUnmount(() => {
    if (timer) clearInterval(timer)
  })

  return { remaining, start }
}
