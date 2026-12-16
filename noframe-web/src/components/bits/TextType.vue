<template>
  <span class="text-type">
    <span>{{ displayed }}</span>
    <span class="caret" aria-hidden="true" />
  </span>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const props = withDefaults(defineProps<{
  words?: string[]
  typeSpeed?: number
  deleteSpeed?: number
  pause?: number
}>(), {
  words: () => ['代码', '设计', '实验', '记录'],
  typeSpeed: 110,
  deleteSpeed: 60,
  pause: 1600,
})

const displayed = ref('')
let wordIndex = 0
let charIndex = 0
let deleting = false
let timer: ReturnType<typeof setTimeout> | undefined
let reduced = false

function tick() {
  const word = props.words[wordIndex] ?? ''
  if (!deleting) {
    charIndex += 1
    displayed.value = word.slice(0, charIndex)
    if (charIndex >= word.length) {
      deleting = true
      timer = setTimeout(tick, props.pause)
      return
    }
    timer = setTimeout(tick, props.typeSpeed)
  } else {
    charIndex -= 1
    displayed.value = word.slice(0, Math.max(charIndex, 0))
    if (charIndex <= 0) {
      deleting = false
      wordIndex = (wordIndex + 1) % props.words.length
      timer = setTimeout(tick, 240)
      return
    }
    timer = setTimeout(tick, props.deleteSpeed)
  }
}

onMounted(() => {
  reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduced) {
    displayed.value = props.words[0] ?? ''
    return
  }
  timer = setTimeout(tick, 300)
})

onBeforeUnmount(() => {
  if (timer) clearTimeout(timer)
})
</script>

<style scoped>
.text-type {
  display: inline-flex;
  min-height: 1.6em;
  align-items: baseline;
  line-height: 1.6;
  white-space: nowrap;
  vertical-align: baseline;
}
.caret {
  display: inline-block;
  width: 0.08em;
  height: 0.86em;
  margin-left: 0.08em;
  background: rgb(var(--acid-rgb));
  animation: blink 1s steps(2, start) infinite;
}
@keyframes blink {
  50% { opacity: 0; }
}
@media (prefers-reduced-motion: reduce) {
  .caret { animation: none; }
}
</style>
