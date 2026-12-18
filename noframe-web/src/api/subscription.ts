import { request } from './http'

export type SubscriptionTargetType = 'SERIES' | 'TAG'

export interface SubscriptionStatusVO {
  subscribed: boolean
  subscriberCount: number
}

export interface SubscriptionVO {
  id: number
  targetType: SubscriptionTargetType
  targetId: number
  targetName: string
  targetSlug: string
  createTime?: string
}

/** 当前用户对某专栏 / 标签的订阅状态 */
export function getSubscriptionStatus(targetType: SubscriptionTargetType, targetId: number) {
  return request<SubscriptionStatusVO>({ url: '/subscriptions/status', params: { targetType, targetId } })
}

/** 订阅专栏 / 标签（幂等） */
export function subscribeTarget(targetType: SubscriptionTargetType, targetId: number) {
  return request<SubscriptionStatusVO>({
    url: '/subscriptions',
    method: 'POST',
    data: { targetType, targetId },
  })
}

/** 取消订阅专栏 / 标签（幂等） */
export function unsubscribeTarget(targetType: SubscriptionTargetType, targetId: number) {
  return request<void>({
    url: '/subscriptions',
    method: 'DELETE',
    params: { targetType, targetId },
  })
}

/** 我的订阅列表 */
export function getMySubscriptions() {
  return request<SubscriptionVO[]>({ url: '/subscriptions/mine' })
}
