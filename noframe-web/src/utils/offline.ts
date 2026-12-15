export type OfflineContentType = 'ARTICLE' | 'NOTE'

export interface OfflineItem {
  key: string
  type: OfflineContentType
  id: number
  slug: string
  title: string
  summary: string
  content: string
  publishTime?: string
  savedAt: string
  payload: unknown
}

const DB_NAME = 'noframe-offline'
const STORE_NAME = 'contents'
const DB_VERSION = 1

let dbPromise: Promise<IDBDatabase> | null = null

function openDb(): Promise<IDBDatabase> {
  if (typeof indexedDB === 'undefined') {
    return Promise.reject(new Error('当前浏览器不支持离线存储'))
  }
  if (dbPromise) {
    return dbPromise
  }
  dbPromise = new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION)
    request.onupgradeneeded = () => {
      const db = request.result
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'key' })
      }
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error || new Error('离线存储初始化失败'))
  })
  return dbPromise
}

function requestToPromise<T>(request: IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error || new Error('离线存储操作失败'))
  })
}

export function offlineKey(type: OfflineContentType, slug: string) {
  return `${type}:${slug}`
}

export async function saveOfflineItem(item: OfflineItem): Promise<void> {
  const db = await openDb()
  const transaction = db.transaction(STORE_NAME, 'readwrite')
  await requestToPromise(transaction.objectStore(STORE_NAME).put(item))
}

export async function getOfflineItem(type: OfflineContentType, slug: string): Promise<OfflineItem | null> {
  const db = await openDb()
  const transaction = db.transaction(STORE_NAME, 'readonly')
  const result = await requestToPromise(transaction.objectStore(STORE_NAME).get(offlineKey(type, slug)))
  return (result as OfflineItem | undefined) ?? null
}

export async function listOfflineItems(): Promise<OfflineItem[]> {
  const db = await openDb()
  const transaction = db.transaction(STORE_NAME, 'readonly')
  const result = await requestToPromise(transaction.objectStore(STORE_NAME).getAll())
  return (result as OfflineItem[]).sort((a, b) => b.savedAt.localeCompare(a.savedAt))
}

export async function removeOfflineItem(key: string): Promise<void> {
  const db = await openDb()
  const transaction = db.transaction(STORE_NAME, 'readwrite')
  await requestToPromise(transaction.objectStore(STORE_NAME).delete(key))
}

export async function clearOfflineItems(): Promise<void> {
  const db = await openDb()
  const transaction = db.transaction(STORE_NAME, 'readwrite')
  await requestToPromise(transaction.objectStore(STORE_NAME).clear())
}

export async function offlineStorageUsage(): Promise<number> {
  if (typeof navigator === 'undefined' || !navigator.storage?.estimate) {
    return 0
  }
  const estimate = await navigator.storage.estimate()
  return estimate.usage || 0
}
