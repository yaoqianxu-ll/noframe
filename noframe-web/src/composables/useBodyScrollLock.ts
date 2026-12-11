import { onBeforeUnmount, watch } from 'vue'

let lockCount = 0
let originalBodyOverflow = ''
let originalBodyPaddingRight = ''
let originalHtmlOverflow = ''

function lockBody() {
  if (lockCount === 0) {
    const body = document.body
    const html = document.documentElement
    originalBodyOverflow = body.style.overflow
    originalBodyPaddingRight = body.style.paddingRight
    originalHtmlOverflow = html.style.overflow
    const scrollbarWidth = window.innerWidth - html.clientWidth
    // 页面滚动容器可能是 html 而不是 body，两者都要锁
    html.style.overflow = 'hidden'
    body.style.overflow = 'hidden'
    if (scrollbarWidth > 0) {
      body.style.paddingRight = `${scrollbarWidth}px`
    }
  }
  lockCount += 1
}

function unlockBody() {
  if (lockCount === 0) return
  lockCount -= 1
  if (lockCount === 0) {
    document.documentElement.style.overflow = originalHtmlOverflow
    document.body.style.overflow = originalBodyOverflow
    document.body.style.paddingRight = originalBodyPaddingRight
  }
}

/**
 * 打开弹窗/抽屉时锁定页面滚动，关闭时恢复。
 * 多个弹窗叠加时使用引用计数，避免提前解锁。
 */
export function useBodyScrollLock(isActive: () => boolean) {
  let locked = false

  const sync = (active: boolean) => {
    if (active && !locked) {
      lockBody()
      locked = true
    } else if (!active && locked) {
      unlockBody()
      locked = false
    }
  }

  watch(isActive, sync, { immediate: true })

  onBeforeUnmount(() => {
    if (locked) {
      unlockBody()
      locked = false
    }
  })
}
