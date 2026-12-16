<template>
  <RouterLink :to="`/notes/${note.slug}`" class="note-row group">
    <div class="note-date">
      <span class="year">{{ yearOf(note.publishTime || note.createTime) }}</span>
      <span class="month-day">{{ monthDay(note.publishTime || note.createTime) }}</span>
    </div>
    <div class="note-main">
      <h3>{{ note.title }}</h3>
      <p v-if="note.summary">{{ note.summary }}</p>
    </div>
    <div class="note-meta">
      <span v-if="note.categoryName">{{ note.categoryName }}</span>
      <span v-for="tag in note.tags.slice(0, 2)" :key="tag.id">#{{ tag.name }}</span>
      <ArrowUpRight :size="16" class="note-arrow" />
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import type { NoteVO } from '@/api/content'

defineProps<{ note: NoteVO }>()

function parse(value?: string) {
  if (!value) return new Date()
  return new Date(value.replace(' ', 'T'))
}
function yearOf(value?: string) {
  return parse(value).getFullYear()
}
function monthDay(value?: string) {
  const date = parse(value)
  return `${String(date.getMonth() + 1).padStart(2, '0')}.${String(date.getDate()).padStart(2, '0')}`
}
</script>

<style scoped>
.note-row {
  display: grid;
  grid-template-columns: 92px minmax(0, 1fr) auto;
  gap: 24px;
  align-items: center;
  padding: 26px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: background 0.25s;
}
.note-row:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.note-row:hover {
  background: rgb(var(--paper-rgb) / 0.025);
}
[data-theme='light'] .note-row {
  transition: background 0.25s, box-shadow 0.25s;
}
[data-theme='light'] .note-row:hover {
  background: rgb(var(--fx-acid-rgb) / 0.08);
  box-shadow: inset 3px 0 0 rgb(var(--acid-rgb) / 0.5);
}
[data-theme='light'] .note-main p {
  color: rgb(var(--paper-rgb) / 0.52);
}
.note-date {
  display: flex;
  flex-direction: column;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
}
.year {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.36);
  letter-spacing: 0.16em;
}
.month-day {
  margin-top: 2px;
  font-size: 22px;
  color: rgb(var(--paper-rgb) / 0.66);
  transition: color 0.2s;
}
.note-row:hover .month-day {
  color: rgb(var(--acid-rgb));
}
.note-main h3 {
  margin: 0 0 6px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.note-row:hover .note-main h3 {
  color: rgb(var(--acid-rgb));
}
.note-main p {
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.52);
  font-size: 14px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.note-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.note-arrow {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s, transform 0.2s;
}
.note-row:hover .note-arrow {
  color: rgb(var(--acid-rgb));
  transform: rotate(45deg);
}
@media (max-width: 768px) {
  .note-row {
    grid-template-columns: 56px minmax(0, 1fr);
    gap: 14px;
  }
  .note-meta {
    display: none;
  }
}
</style>
