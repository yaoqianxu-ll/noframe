<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import { computed } from 'vue';

import AiBusinessCard from './AiBusinessCard.vue';
import { isBusinessCardTypeSupported } from './business-card-registry';

import { renderAgentMarkdown } from '@/modules/ai/utils/markdown';
import type { AiMessage, AiMessageBlock } from '@/shared/types/ai';

const props = defineProps<{ message: AiMessage; streaming?: boolean }>();

/**
 * Structured blocks win when present. Legacy messages and deployments that have
 * not shipped block events keep rendering `content` as one Markdown document.
 */
const blocks = computed(() => props.message.blocks ?? []);
const useBlocks = computed(() => blocks.value.length > 0);
type RenderGroup = {
  id: string;
  kind: 'text' | 'cards';
  blocks: AiMessageBlock[];
};

const renderGroups = computed<RenderGroup[]>(() => {
  const groups: RenderGroup[] = [];
  for (const block of blocks.value) {
    if (block.type === 'business_card') {
      const last = groups[groups.length - 1];
      if (last && last.kind === 'cards') {
        last.blocks.push(block);
      } else {
        groups.push({ id: block.id, kind: 'cards', blocks: [block] });
      }
      continue;
    }
    groups.push({ id: block.id, kind: 'text', blocks: [block] });
  }
  return groups;
});

const isRenderableCard = (block: AiMessageBlock) => Boolean(
  block.card && isBusinessCardTypeSupported(block.card.cardType),
);

/** A card is a skeleton until it is both complete and validated. */
const isSkeleton = (block: AiMessageBlock) => block.type === 'business_card'
  && block.status === 'streaming'
  && !isRenderableCard(block);

const fallbackFor = (block: AiMessageBlock) => block.fallbackText
  || block.card?.data.title
  || '这条推荐内容暂时无法展示';
</script>
<template>
  <div v-if="useBlocks" class="agent-blocks">
    <template v-for="group in renderGroups" :key="group.id">
      <div
        v-if="group.kind === 'text'"
        class="agent-blocks__text"
        :class="{ 'agent-blocks__text--streaming': streaming && group.blocks[0].status === 'streaming' }"
        v-html="renderAgentMarkdown(group.blocks[0].content ?? '')"
      />
      <div v-else class="agent-blocks__cards">
        <div v-for="block in group.blocks" :key="block.id" class="agent-blocks__card-item">
          <div v-if="isSkeleton(block)" class="agent-blocks__skeleton" aria-label="内容加载中">
            <span class="agent-blocks__skeleton-cover" />
            <span class="agent-blocks__skeleton-lines">
              <span />
              <span />
            </span>
          </div>
          <AiBusinessCard v-else-if="isRenderableCard(block)" :card="block.card!" />
          <p v-else class="agent-blocks__fallback">{{ fallbackFor(block) }}</p>
        </div>
      </div>
    </template>
  </div>
  <div
    v-else-if="message.content"
    class="agent-blocks__text"
    :class="{ 'agent-blocks__text--streaming': streaming }"
    v-html="renderAgentMarkdown(message.content)"
  />
</template>
<style scoped>
.agent-blocks {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.agent-blocks__cards {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: flex-start;
}

.agent-blocks__card-item {
  flex: 0 1 340px;
  min-width: 0;
}

.agent-blocks__skeleton {
  display: flex;
  align-self: flex-start;
  width: min(100%, 340px);
  gap: 12px;
  padding: 10px;
  border: 1px solid var(--sh-border, #e4e4e7);
  border-radius: 8px;
  background: #fff;
  flex-direction: column;
}

.agent-blocks__skeleton-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  border-radius: 6px;
  background: #f4f4f5;
  animation: agent-block-pulse 1.2s ease-in-out infinite;
}

.agent-blocks__skeleton-lines {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
}

.agent-blocks__skeleton-lines span {
  height: 12px;
  border-radius: 4px;
  background: #f4f4f5;
  animation: agent-block-pulse 1.2s ease-in-out infinite;
}

.agent-blocks__skeleton-lines span:last-child {
  width: 60%;
}

.agent-blocks__fallback {
  align-self: flex-start;
  width: min(100%, 340px);
  margin: 0;
  padding: 10px 12px;
  border: 1px dashed var(--sh-border, #e4e4e7);
  border-radius: 8px;
  color: #71717a;
  font-size: 13px;
  line-height: 1.6;
}

@keyframes agent-block-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.55; }
}
</style>
