/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type { AiBusinessCardType } from '@/shared/types/ai';

/**
 * The extension point for new card types. A type must be registered here before
 * the renderer will draw it, which is what keeps an unknown `cardType` from the
 * server degrading into a broken card instead of readable fallback text.
 *
 * Presentation is intentionally data-driven: every type shares one card shell
 * and differs only by label and accent, so adding a business type is a one-line
 * change rather than a new component.
 */
export interface BusinessCardDescriptor {
  /** Badge text shown on the card. */
  label: string;
  /** Modifier class suffix used for the accent colour. */
  accent: 'video' | 'live' | 'assessment' | 'activity' | 'product' | 'course' | 'post' | 'consultant';
  /** Default call-to-action when the server omits an action label. */
  defaultActionLabel: string;
}

const registry = new Map<AiBusinessCardType, BusinessCardDescriptor>([
  ['video', { label: '视频', accent: 'video', defaultActionLabel: '去观看' }],
  ['live', { label: '直播', accent: 'live', defaultActionLabel: '看直播' }],
  ['assessment', { label: '测评', accent: 'assessment', defaultActionLabel: '参与测评' }],
  ['activity', { label: '活动', accent: 'activity', defaultActionLabel: '看活动' }],
  ['product', { label: '商品', accent: 'product', defaultActionLabel: '看商品' }],
  ['course', { label: '课程', accent: 'course', defaultActionLabel: '去学习' }],
  ['post', { label: '动态', accent: 'post', defaultActionLabel: '查看' }],
  ['consultant', { label: '咨询师', accent: 'consultant', defaultActionLabel: '预约咨询' }],
]);

export const getBusinessCardDescriptor = (cardType: AiBusinessCardType) => registry.get(cardType);

export const isBusinessCardTypeSupported = (cardType: string) => registry.has(cardType as AiBusinessCardType);

export const registerBusinessCard = (cardType: AiBusinessCardType, descriptor: BusinessCardDescriptor) => {
  registry.set(cardType, descriptor);
};
