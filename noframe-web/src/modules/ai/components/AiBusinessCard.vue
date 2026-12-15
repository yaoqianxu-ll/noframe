<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';

import { getBusinessCardDescriptor } from './business-card-registry';

import { assessmentApi } from '@/shared/api/assessment.api';
import type { AiBusinessCard, AiCardAction } from '@/shared/types/ai';
import { assessmentAnswerRoute, resolveBusinessTarget } from '@/shared/utils/ai-card-navigation';

const props = defineProps<{ card: AiBusinessCard }>();

const router = useRouter();
const descriptor = computed(() => getBusinessCardDescriptor(props.card.cardType));
const badgeLabel = computed(() => descriptor.value?.label || props.card.cardType);
const title = computed(() => props.card.data.title?.trim() || descriptor.value?.label || '推荐内容');
const summary = computed(() => props.card.data.summary?.trim() || '');
const priceText = computed(() => props.card.data.priceText?.trim() || '');
const originalPriceText = computed(() => props.card.data.originalPriceText?.trim() || '');
const labels = computed(() => props.card.data.labels ?? []);
const meta = computed(() => props.card.data.meta ?? []);
const images = computed(() => (props.card.data.images ?? []).filter(Boolean).slice(0, 3));
const coverUrl = computed(() => props.card.data.coverUrl?.trim() || '');
const authorName = computed(() => props.card.data.authorName?.trim() || '');
const authorAvatarUrl = computed(() => props.card.data.authorAvatarUrl?.trim() || '');
const authorTitle = computed(() => props.card.data.authorTitle?.trim() || '');
const isPostCard = computed(() => props.card.cardType === 'post');
const isAssessmentCard = computed(() => props.card.cardType === 'assessment');
const hasCover = computed(() => Boolean(coverUrl.value) && !isPostCard.value && !isAssessmentCard.value);
const postThumbs = computed(() => {
  if (isPostCard.value) {
    if (images.value.length) return images.value;
    if (coverUrl.value) return [coverUrl.value];
  }
  return [];
});

/** Only actions this client can actually route are rendered. */
const actions = computed(() => (props.card.actions ?? []).filter(
  (action) => resolveBusinessTarget(props.card.resource, action).ok,
));

const actionLabel = (action: AiCardAction) => action.label || descriptor.value?.defaultActionLabel || '查看详情';

const runAction = async (action: AiCardAction) => {
  const target = resolveBusinessTarget(props.card.resource, action);
  if (!target.ok) return;
  if (target.mode === 'push') {
    await router.push(target.url);
    return;
  }

  // Answering needs a user-side plan first; the task id alone cannot open the
  // answer page. On failure the user stays put instead of hitting a dead route.
  try {
    const plan = await assessmentApi.createPlan(Number(target.taskId));
    const taskNo = plan.data?.taskNo;
    if (!taskNo) return;
    await router.push(assessmentAnswerRoute(target.taskId, taskNo));
  } catch {
    // Toasting belongs to the page, not the card.
  }
};
</script>

<template>
  <article
    class="agent-card"
    :class="[`agent-card--${descriptor?.accent ?? 'course'}`, {
      'agent-card--post': isPostCard,
      'agent-card--assessment': isAssessmentCard,
      'agent-card--with-cover': hasCover,
      'agent-card--no-cover': !hasCover,
    }]"
  >
    <header v-if="isPostCard" class="agent-card__top agent-card__top--post">
      <div class="agent-card__author">
        <img v-if="authorAvatarUrl" class="agent-card__author-avatar" :src="authorAvatarUrl" :alt="authorName || title" loading="lazy" decoding="async">
        <div class="agent-card__author-copy">
          <strong>{{ authorName || title }}</strong>
          <span v-if="authorTitle">{{ authorTitle }}</span>
        </div>
      </div>
      <span class="agent-card__badge">{{ badgeLabel }}</span>
    </header>

    <header v-else-if="!hasCover || isAssessmentCard || card.data.statusText" class="agent-card__top">
      <span v-if="!hasCover || isAssessmentCard" class="agent-card__badge">{{ badgeLabel }}</span>
      <span v-if="card.data.statusText" class="agent-card__status">{{ card.data.statusText }}</span>
    </header>

    <strong class="agent-card__title">{{ title }}</strong>

    <div v-if="hasCover" class="agent-card__media">
      <span class="agent-card__badge agent-card__badge--overlay">{{ badgeLabel }}</span>
      <img :src="coverUrl" :alt="title" loading="lazy" decoding="async">
    </div>

    <p v-if="summary" class="agent-card__summary">{{ summary }}</p>

    <div v-if="isPostCard && postThumbs.length" class="agent-card__thumbs" aria-label="帖子图片">
      <img
        v-for="(image, index) in postThumbs"
        :key="`${image}-${index}`"
        :src="image"
        :alt="`${title} 图片 ${index + 1}`"
        loading="lazy"
        decoding="async"
      >
    </div>

    <div v-if="isPostCard && meta.length" class="agent-card__stats" aria-label="互动数据">
      <span v-for="item in meta" :key="`${item.label}-${item.value}`">{{ item.label }} {{ item.value }}</span>
    </div>

    <div v-else-if="!isAssessmentCard && meta.length" class="agent-card__meta">
      <span v-for="item in meta" :key="`${item.label}-${item.value}`">{{ item.label }} {{ item.value }}</span>
    </div>

    <div v-if="!isPostCard && !isAssessmentCard && labels.length" class="agent-card__labels">
      <span v-for="label in labels.slice(0, 3)" :key="label">{{ label }}</span>
    </div>

    <div v-if="!isPostCard && !isAssessmentCard && (priceText || originalPriceText)" class="agent-card__price">
      <span v-if="priceText" class="agent-card__price-value">{{ priceText }}</span>
      <span v-if="originalPriceText" class="agent-card__price-origin">原价 {{ originalPriceText }}</span>
    </div>

    <div v-if="actions.length" class="agent-card__actions">
      <button
        v-for="action in actions"
        :key="action.type"
        class="agent-card__action"
        type="button"
        @click.stop="runAction(action)"
      >{{ actionLabel(action) }}</button>
    </div>
  </article>
</template>

<style scoped>
.agent-card {
  --agent-card-accent: #2563eb;
  --agent-card-accent-soft: #eff6ff;
  --agent-card-accent-ink: #1d4ed8;

  display: flex;
  flex-direction: column;
  gap: 10px;
  width: min(100%, 340px);
  align-self: flex-start;
  padding: 12px;
  overflow: hidden;
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 18px;
  background: #ffffff;
  color: inherit;
  font: inherit;
  text-align: left;
  box-shadow: none;
}

.agent-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-height: 22px;
}

.agent-card__top--post {
  align-items: flex-start;
}

.agent-card__author {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 8px;
}

.agent-card__author-avatar {
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
  border: 1px solid rgba(148, 163, 184, 0.2);
  border-radius: 50%;
  object-fit: cover;
  background: #f8fafc;
}

.agent-card__author-copy {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.agent-card__author-copy strong {
  color: #111827;
  font-size: 13px;
  font-weight: 800;
  line-height: 1.25;
}

.agent-card__author-copy span {
  color: #6b7280;
  font-size: 11px;
  line-height: 1.2;
}

.agent-card__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 2px 8px;
  border-radius: 9999px;
  background: var(--agent-card-accent-soft);
  color: var(--agent-card-accent-ink);
  font-size: 11px;
  font-weight: 700;
  line-height: 1.2;
  white-space: nowrap;
}

.agent-card__badge--overlay {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 1;
}

.agent-card__status {
  color: #6b7280;
  font-size: 11px;
  line-height: 1.2;
  white-space: nowrap;
}

.agent-card--video {
  --agent-card-accent: #4338ca;
  --agent-card-accent-soft: #eef2ff;
  --agent-card-accent-ink: #4338ca;
}

.agent-card--live {
  --agent-card-accent: #b91c1c;
  --agent-card-accent-soft: #fef2f2;
  --agent-card-accent-ink: #b91c1c;
}

.agent-card--assessment {
  --agent-card-accent: #15803d;
  --agent-card-accent-soft: #f0fdf4;
  --agent-card-accent-ink: #15803d;
}

.agent-card--activity {
  --agent-card-accent: #c2410c;
  --agent-card-accent-soft: #fff7ed;
  --agent-card-accent-ink: #c2410c;
}

.agent-card--product {
  --agent-card-accent: #a21caf;
  --agent-card-accent-soft: #fdf4ff;
  --agent-card-accent-ink: #a21caf;
}

.agent-card--course {
  --agent-card-accent: #1d4ed8;
  --agent-card-accent-soft: #eff6ff;
  --agent-card-accent-ink: #1d4ed8;
}

.agent-card--post {
  --agent-card-accent: #334155;
  --agent-card-accent-soft: #f1f5f9;
  --agent-card-accent-ink: #334155;
}

.agent-card--consultant {
  --agent-card-accent: #0e7490;
  --agent-card-accent-soft: #ecfeff;
  --agent-card-accent-ink: #0e7490;
}

.agent-card__title {
  display: -webkit-box;
  overflow: hidden;
  color: #111827;
  font-size: 15px;
  font-weight: 800;
  line-height: 1.42;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.agent-card__media {
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 12px;
  background: #f8fafc;
  aspect-ratio: 16 / 9;
}

.agent-card__media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.agent-card__summary {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: #6b7280;
  font-size: 12px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.agent-card__thumbs {
  display: flex;
  flex-wrap: nowrap;
  gap: 6px;
  min-width: 0;
}

.agent-card__thumbs img {
  width: 50px;
  height: 50px;
  flex: 0 0 auto;
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 3px;
  object-fit: cover;
  background: #f8fafc;
}

.agent-card__stats {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 10px;
  color: #6b7280;
  font-size: 11px;
  line-height: 1.4;
}

.agent-card__stats span {
  white-space: nowrap;
}

.agent-card__meta,
.agent-card__labels {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 8px;
}

.agent-card__meta span,
.agent-card__labels span {
  padding: 2px 7px;
  border-radius: 9999px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  background: #f8fafc;
  color: #52525b;
  font-size: 11px;
  line-height: 1.4;
}

.agent-card__price {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 6px 8px;
}

.agent-card__price-value {
  color: var(--agent-card-accent-ink);
  font-size: 15px;
  font-weight: 800;
  line-height: 1.2;
}

.agent-card__price-origin {
  color: #9ca3af;
  font-size: 11px;
  line-height: 1.2;
  text-decoration: line-through;
  white-space: nowrap;
}

.agent-card__actions {
  display: flex;
  justify-content: center;
  padding-top: 2px;
}

.agent-card__action {
  appearance: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 50%;
  min-width: 128px;
  padding: 7px 12px;
  border: 1px solid #9ca3af;
  border-radius: 9999px;
  background: #ffffff;
  color: #111827;
  font-size: 11px;
  font-weight: 700;
  line-height: 1.1;
  font-family: inherit;
  cursor: pointer;
  transition:
    background-color 0.15s ease,
    border-color 0.15s ease,
    color 0.15s ease;
}

.agent-card__action:hover {
  background: #f9fafb;
  border-color: #94a3b8;
}

.agent-card__action:active {
  background: #f3f4f6;
}

@media (max-width: 767px) {
  .agent-card {
    width: 100%;
    max-width: none;
  }

  .agent-card__title {
    font-size: 14px;
  }

  .agent-card__action {
    min-width: 112px;
  }
}
</style>
