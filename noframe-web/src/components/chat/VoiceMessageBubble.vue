<template>
  <div class="voice-msg" :class="{ playing }">
    <button
      type="button"
      class="voice-trigger"
      :disabled="!safeSrc"
      :title="playing ? '暂停' : failed ? '点击重试' : '播放语音'"
      @click="toggle"
    >
      <span class="voice-icon">
        <Pause v-if="playing" :size="13" />
        <Play v-else :size="13" />
      </span>
      <span class="voice-wave" aria-hidden="true">
        <i
          v-for="(height, index) in BARS"
          :key="index"
          :style="{ height: `${height}px`, opacity: progress > index / BARS.length ? 1 : 0.32 }"
        />
      </span>
      <span class="voice-time">{{ timeLabel }}</span>
    </button>
    <audio
      ref="audioEl"
      :src="safeSrc"
      preload="none"
      @loadedmetadata="onLoadedMetadata"
      @timeupdate="onTimeUpdate"
      @ended="onEnded"
      @pause="onPause"
      @play="onPlay"
      @error="onError"
    />
    <p v-if="failed" class="voice-error" @click="toggle">语音加载失败，点击重试</p>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { Pause, Play } from 'lucide-vue-next'

const props = withDefaults(defineProps<{
  src?: string
  duration?: number
}>(), {
  src: '',
  duration: 0,
})

const BARS = [7, 12, 9, 16, 11, 18, 8, 14, 10, 16, 9, 13, 7, 11]
const audioEl = ref<HTMLAudioElement>()
const playing = ref(false)
const failed = ref(false)
const current = ref(0)
const total = ref(0)

const safeSrc = computed(() => (/^(https?:\/\/|\/uploads\/)/i.test(props.src || '') ? props.src : ''))
const duration = computed(() => total.value || props.duration || 0)
const progress = computed(() => (duration.value > 0 ? Math.min(1, current.value / duration.value) : 0))
const timeLabel = computed(() => {
  if (failed.value) return '--'
  const seconds = playing.value || current.value > 0 ? current.value : duration.value
  return formatDuration(seconds)
})

function formatDuration(value: number) {
  const seconds = Math.max(0, Math.round(Number(value) || 0))
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}

function onLoadedMetadata() {
  total.value = audioEl.value?.duration && Number.isFinite(audioEl.value.duration) ? audioEl.value.duration : 0
}

function onTimeUpdate() {
  current.value = audioEl.value?.currentTime || 0
}

function onPlay() {
  playing.value = true
}

function onPause() {
  playing.value = false
}

function onEnded() {
  playing.value = false
  current.value = 0
  try {
    if (audioEl.value) audioEl.value.currentTime = 0
  } catch {
    // iOS 在部分状态下重置 currentTime 会抛异常，忽略即可
  }
}

function onError() {
  failed.value = true
  playing.value = false
}

async function toggle() {
  const audio = audioEl.value
  if (!audio || !safeSrc.value) return
  if (playing.value) {
    audio.pause()
    return
  }
  if (failed.value) {
    failed.value = false
    try {
      audio.load()
    } catch {
      // 忽略重新加载异常，继续尝试播放
    }
  }
  try {
    await audio.play()
    failed.value = false
  } catch {
    failed.value = true
  }
}

onBeforeUnmount(() => {
  audioEl.value?.pause()
})
</script>

<style scoped>
.voice-msg {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.voice-trigger {
  display: inline-flex;
  min-width: 168px;
  align-items: center;
  gap: 9px;
  padding: 2px 1px;
  color: inherit;
  text-align: left;
}
.voice-trigger:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.voice-icon {
  display: grid;
  width: 24px;
  height: 24px;
  flex: none;
  place-items: center;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.18);
  color: rgb(var(--acid-rgb));
}
.voice-wave {
  display: flex;
  height: 18px;
  flex: 1;
  align-items: center;
  gap: 2px;
}
.voice-wave i {
  width: 2px;
  background: rgb(var(--paper-rgb) / 0.72);
  transition: opacity 0.15s;
}
.playing .voice-wave i {
  background: rgb(var(--acid-rgb) / 0.9);
}
.voice-time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.voice-error {
  margin: 0;
  font-size: 10px;
  color: rgb(var(--ember-rgb));
  cursor: pointer;
}
audio {
  display: none;
}
</style>
