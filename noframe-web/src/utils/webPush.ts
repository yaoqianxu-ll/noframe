import { subscribePush, unsubscribePush } from '@/api/newsletter'

export type PushState = 'unsupported' | 'denied' | 'subscribed' | 'default'

export function pushSupported(): boolean {
  return 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
}

function urlBase64ToUint8Array(base64String: string): Uint8Array {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4)
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/')
  const raw = window.atob(base64)
  const output = new Uint8Array(raw.length)
  for (let i = 0; i < raw.length; i += 1) {
    output[i] = raw.charCodeAt(i)
  }
  return output
}

export async function getPushState(): Promise<PushState> {
  if (!pushSupported()) return 'unsupported'
  if (Notification.permission === 'denied') return 'denied'
  try {
    const registration = await navigator.serviceWorker.getRegistration()
    const subscription = await registration?.pushManager.getSubscription()
    if (subscription) return 'subscribed'
    return Notification.permission === 'granted' ? 'default' : 'default'
  } catch {
    return 'default'
  }
}

export async function enableWebPush(publicKey: string): Promise<void> {
  if (!pushSupported()) {
    throw new Error('当前浏览器不支持 Web Push')
  }
  const permission = Notification.permission === 'granted'
    ? 'granted'
    : await Notification.requestPermission()
  if (permission !== 'granted') {
    throw new Error('浏览器已拒绝通知权限，请在浏览器设置中允许通知后重试')
  }
  const registration = await navigator.serviceWorker.ready
  let subscription = await registration.pushManager.getSubscription()
  if (!subscription) {
    subscription = await registration.pushManager.subscribe({
      userVisibleOnly: true,
      // TypeScript 5.7+ 将 Uint8Array 泛型化后不再直接匹配 BufferSource，这里显式收窄
      applicationServerKey: urlBase64ToUint8Array(publicKey) as BufferSource,
    })
  }
  const data = subscription.toJSON()
  await subscribePush({
    endpoint: subscription.endpoint,
    keys: {
      p256dh: data.keys?.p256dh || '',
      auth: data.keys?.auth || '',
    },
  })
}

export async function disableWebPush(): Promise<void> {
  if (!pushSupported()) return
  const registration = await navigator.serviceWorker.getRegistration()
  const subscription = await registration?.pushManager.getSubscription()
  if (!subscription) return
  await unsubscribePush(subscription.endpoint).catch(() => undefined)
  await subscription.unsubscribe()
}
