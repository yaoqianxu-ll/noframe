import type { Directive } from 'vue'

let observer: IntersectionObserver | null = null

function ensureObserver() {
  if (observer || typeof window === 'undefined' || !('IntersectionObserver' in window)) {
    return observer
  }
  observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          entry.target.classList.add('nf-reveal-visible')
          observer?.unobserve(entry.target)
        }
      }
    },
    { threshold: 0.1, rootMargin: '0px 0px -5% 0px' },
  )
  return observer
}

/**
 * v-reveal：元素进入视口时淡入上移。
 * 用法：v-reveal 或 v-reveal="120"（延迟毫秒）
 */
export const revealDirective: Directive<HTMLElement, number | undefined> = {
  mounted(el, binding) {
    const reduced =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (reduced) {
      el.classList.add('nf-reveal-visible')
      return
    }
    el.classList.add('nf-reveal')
    if (binding.value) {
      el.style.transitionDelay = `${binding.value}ms`
    }
    ensureObserver()?.observe(el)
  },
  unmounted(el) {
    observer?.unobserve(el)
  },
}
