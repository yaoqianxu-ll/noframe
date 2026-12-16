<template>
  <div class="spatial-fallback" :class="{ 'is-loading': loading }">
    <div class="fallback-field" aria-hidden="true">
      <span class="fallback-ring fallback-ring--outer" />
      <span class="fallback-ring fallback-ring--middle" />
      <span class="fallback-ring fallback-ring--inner" />
      <span class="fallback-axis fallback-axis--x" />
      <span class="fallback-axis fallback-axis--y" />
      <span class="fallback-core">N</span>
    </div>

    <div v-if="loading" class="fallback-loading" role="status" aria-live="polite">
      <span class="loading-dot" aria-hidden="true" />
      <p>正在载入内容索引</p>
      <span class="loading-caption">INDEXING CONTENT</span>
    </div>

    <div v-else-if="items.length" class="fallback-items" aria-label="首页内容入口">
      <button
        v-for="(item, index) in items"
        :key="item.id"
        type="button"
        class="fallback-node"
        :data-type="item.type"
        @click="emit('select', item.path)"
      >
        <span class="node-kind">
          <i aria-hidden="true" />
          {{ SPATIAL_TYPE_LABELS[item.type] }}
          <em>{{ String(index + 1).padStart(2, '0') }}</em>
        </span>
        <strong>{{ item.title }}</strong>
        <span class="node-meta">{{ item.meta }}</span>
        <ArrowUpRight :size="15" class="node-arrow" aria-hidden="true" />
      </button>
    </div>

    <div v-else class="fallback-empty">
      <span class="fallback-core">N</span>
      <p>内容正在抵达</p>
      <span>DESIGNING THE UNKNOWN</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ArrowUpRight } from 'lucide-vue-next'
import { SPATIAL_TYPE_LABELS, type SpatialItem } from './homeScene'

defineProps<{
  items: SpatialItem[]
  loading?: boolean
}>()

const emit = defineEmits<{
  select: [path: string]
}>()
</script>

<style scoped>
.spatial-fallback {
  position: relative;
  display: grid;
  min-height: 100%;
  overflow: hidden;
  isolation: isolate;
  background:
    radial-gradient(circle at 50% 45%, rgb(var(--fx-acid-rgb) / 0.1), transparent 42%),
    radial-gradient(circle at 82% 12%, rgb(var(--fx-teal-rgb) / 0.09), transparent 38%);
}
.fallback-field {
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.8;
}
.fallback-ring {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  border-radius: 999px;
  transform: translate(-50%, -50%);
}
.fallback-ring--outer {
  width: min(78%, 560px);
  aspect-ratio: 1;
  border-style: dashed;
}
.fallback-ring--middle {
  width: min(54%, 390px);
  aspect-ratio: 1;
  border-color: rgb(var(--acid-rgb) / 0.18);
}
.fallback-ring--inner {
  width: min(29%, 210px);
  aspect-ratio: 1;
  border-color: rgb(var(--fx-teal-rgb) / 0.16);
}
.fallback-axis {
  position: absolute;
  background: linear-gradient(90deg, transparent, rgb(var(--paper-rgb) / 0.1), transparent);
}
.fallback-axis--x {
  top: 50%;
  left: 5%;
  width: 90%;
  height: 1px;
}
.fallback-axis--y {
  top: 5%;
  left: 50%;
  width: 1px;
  height: 90%;
  background: linear-gradient(180deg, transparent, rgb(var(--paper-rgb) / 0.1), transparent);
}
.fallback-core {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  border-radius: 999px;
  background: rgb(var(--surface-2-rgb) / 0.72);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  font-weight: 700;
  transform: translate(-50%, -50%);
}
.fallback-items {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 11px;
  align-content: center;
  min-height: 100%;
  padding: 26px 20px;
}
.fallback-node {
  --node-rgb: var(--acid-rgb);
  position: relative;
  display: flex;
  min-width: 0;
  min-height: 94px;
  flex-direction: column;
  align-items: flex-start;
  justify-content: flex-end;
  gap: 4px;
  padding: 14px 34px 13px 15px;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--surface-2-rgb) / 0.78);
  color: rgb(var(--paper-rgb));
  text-align: left;
  backdrop-filter: blur(12px);
  transition:
    transform 0.3s cubic-bezier(0.16, 1, 0.3, 1),
    border-color 0.25s,
    background 0.25s;
}
.fallback-node::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 2px;
  background: rgb(var(--node-rgb));
  box-shadow: 0 0 20px rgb(var(--node-rgb) / 0.5);
}
.fallback-node::after {
  content: '';
  position: absolute;
  top: -40%;
  right: -22%;
  width: 90px;
  height: 90px;
  border: 1px solid rgb(var(--node-rgb) / 0.16);
  border-radius: 999px;
}
.fallback-node[data-type='article'] {
  --node-rgb: var(--acid-rgb);
}
.fallback-node[data-type='work'] {
  --node-rgb: var(--ember-rgb);
}
.fallback-node[data-type='lab'] {
  --node-rgb: var(--fx-teal-rgb);
}
.fallback-node:hover,
.fallback-node:focus-visible {
  z-index: 2;
  border-color: rgb(var(--node-rgb) / 0.62);
  background: rgb(var(--surface-rgb) / 0.94);
  outline: none;
  transform: translateY(-3px);
}
.fallback-node:focus-visible {
  box-shadow: 0 0 0 2px rgb(var(--acid-rgb) / 0.65);
}
.node-kind {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  line-height: 1;
  letter-spacing: 0.16em;
  color: rgb(var(--node-rgb));
}
.node-kind i {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: rgb(var(--node-rgb));
  box-shadow: 0 0 9px rgb(var(--node-rgb) / 0.8);
}
.node-kind em {
  margin-left: auto;
  color: rgb(var(--paper-rgb) / 0.28);
  font-style: normal;
}
.fallback-node strong {
  display: -webkit-box;
  overflow: hidden;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 600;
  line-height: 1.28;
  letter-spacing: -0.015em;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.node-meta {
  max-width: 100%;
  overflow: hidden;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.42);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.node-arrow {
  position: absolute;
  top: 13px;
  right: 12px;
  color: rgb(var(--paper-rgb) / 0.34);
  transition:
    color 0.2s,
    transform 0.2s;
}
.fallback-node:hover .node-arrow,
.fallback-node:focus-visible .node-arrow {
  color: rgb(var(--node-rgb));
  transform: translate(2px, -2px);
}
.fallback-loading,
.fallback-empty {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  text-align: center;
}
.fallback-loading p,
.fallback-empty p {
  margin: 0;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.68);
}
.loading-caption,
.fallback-empty > span:last-child {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.34);
}
.fallback-loading .loading-dot {
  width: 7px;
  height: 7px;
  margin-bottom: 8px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 20px rgb(var(--acid-rgb) / 0.9);
  animation: loading-pulse 1.2s ease-in-out infinite;
}
.fallback-empty .fallback-core {
  position: relative;
  top: auto;
  left: auto;
  margin-bottom: 9px;
  transform: none;
}
@keyframes loading-pulse {
  50% {
    opacity: 0.35;
    transform: scale(0.7);
  }
}
@media (max-width: 520px) {
  .fallback-items {
    gap: 8px;
    padding: 18px 12px;
  }
  .fallback-node {
    min-height: 88px;
    padding: 12px 30px 11px 12px;
  }
  .fallback-node strong {
    font-size: 14px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .fallback-node,
  .node-arrow {
    transition: none;
  }
  .fallback-loading .loading-dot {
    animation: none;
  }
}
</style>
