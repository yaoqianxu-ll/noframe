/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type { AiBusinessResource, AiCardAction } from '@/shared/types/ai';

/**
 * The only place that turns a business resource into a Web route. Keeping the
 * mapping here means the message protocol never carries a platform path, and an
 * unmappable resource degrades to a non-clickable card instead of a dead link.
 */

export type ResolvedNavigation =
  | { ok: true; mode: 'push'; url: string }
  | { ok: true; mode: 'deferred'; intent: 'start_assessment'; taskId: string }
  | { ok: false; reason: 'unsupported_resource' | 'missing_param' | 'unavailable_route' };

const encode = (value: string) => encodeURIComponent(value);

export const resolveBusinessTarget = (
  resource: AiBusinessResource,
  action: AiCardAction,
): ResolvedNavigation => {
  if (action.type === 'start_assessment') {
    // Answering requires a user-side plan (`taskNo`) that only the assessment
    // API can mint, so navigation is deferred to the card's click handler.
    if (resource.kind !== 'assessment_task') return { ok: false, reason: 'unsupported_resource' };
    if (!resource.taskId) return { ok: false, reason: 'missing_param' };
    return { ok: true, mode: 'deferred', intent: 'start_assessment', taskId: resource.taskId };
  }

  switch (resource.kind) {
    case 'course':
      return { ok: true, mode: 'push', url: `/course/${encode(resource.courseId)}` };
    case 'video':
      // First release always lands on course detail; `videoId` is reserved for a
      // later deep link into the learn page.
      return { ok: true, mode: 'push', url: `/course/${encode(resource.courseId)}` };
    case 'live':
      return { ok: true, mode: 'push', url: `/course/live/${encode(resource.liveId)}` };
    case 'post':
      return { ok: true, mode: 'push', url: `/community/post/${encode(resource.postNo)}` };
    case 'consultant':
      return { ok: true, mode: 'push', url: `/consult/${encode(resource.consultantId)}` };
    case 'activity':
      return {
        ok: true,
        mode: 'push',
        url: resource.activityScope === 'community'
          ? `/community/activity/${encode(resource.activityId)}`
          : `/activity/${encode(resource.activityId)}`,
      };
    case 'product':
      return { ok: true, mode: 'push', url: `/mall/product/${encode(resource.productId)}` };
    case 'assessment_task':
      // An assessment card only supports `start_assessment`; there is no
      // per-task detail route for a plain open_detail intent.
      return { ok: false, reason: 'unavailable_route' };
    default:
      return { ok: false, reason: 'unsupported_resource' };
  }
};

/** Route used after a plan exists. `id` is the task id, `taskNo` the plan. */
export const assessmentAnswerRoute = (taskId: string, taskNo: string) => ({
  path: `/healing/assessment/${taskId}`,
  query: { taskNo },
});
