<template>
  <!-- 触发按钮：由父组件放进文章页操作区（.interaction-bar），样式与 .interaction-btn 对齐 -->
  <button
    class="listen-trigger"
    :class="{ active: active, speaking: state === 'playing' }"
    type="button"
    :aria-pressed="active"
    :title="active ? '收起朗读播放器' : '用浏览器朗读正文'"
    @click="handleTrigger"
  >
    <Headphones :size="18" aria-hidden="true" />
    <span>听文章</span>
  </button>

  <Teleport to="body">
    <!-- 播放器浮条 -->
    <Transition name="listen-bar">
      <section v-if="visible" class="listen-bar" role="region" aria-label="听文章播放器">
        <div class="listen-row">
          <button
            class="listen-play"
            type="button"
            :aria-label="playLabel"
            :title="playLabel"
            @click="togglePlay"
          >
            <Pause v-if="state === 'playing'" :size="17" aria-hidden="true" />
            <Play v-else :size="17" aria-hidden="true" />
          </button>
          <button class="listen-stop" type="button" aria-label="停止朗读" title="停止朗读" @click="stop">
            <Square :size="13" aria-hidden="true" />
          </button>
          <div class="listen-info">
            <p class="listen-sentence" :title="displaySentence">{{ displaySentence }}</p>
          </div>
          <button class="listen-close" type="button" aria-label="关闭播放器" title="关闭" @click="close">
            <X :size="15" aria-hidden="true" />
          </button>
        </div>

        <div class="listen-row listen-options">
          <div class="listen-progress" role="progressbar" :aria-valuenow="Math.round(progress)" aria-valuemin="0" aria-valuemax="100">
            <div class="listen-progress-bar" :style="{ width: `${progress}%` }" />
          </div>
          <span class="listen-percent">{{ progressLabel }}</span>
          <button class="listen-rate" type="button" :title="`语速 ${rateLabel}，点击切换`" @click="cycleRate">
            <Gauge :size="12" aria-hidden="true" />
            <span>{{ rateLabel }}</span>
          </button>
          <label class="listen-voice-wrap" title="朗读音色">
            <Volume2 :size="12" aria-hidden="true" />
            <select class="listen-voice" :value="voiceURI" @change="onVoiceChange">
              <option value="">默认音色</option>
              <option v-for="voice in voiceOptions" :key="voice.value" :value="voice.value">
                {{ voice.label }}
              </option>
            </select>
          </label>
        </div>
      </section>
    </Transition>

    <!-- 轻提示：不支持语音朗读 / 没有正文 -->
    <Transition name="listen-fade">
      <p v-if="notice" class="listen-notice" role="status">{{ notice }}</p>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Gauge, Headphones, Pause, Play, Square, Volume2, X } from 'lucide-vue-next'
import {
  SPEECH_RATES,
  collectSpeechVoices,
  extractReadableText,
  isSpeechSupported,
  splitIntoSegments,
  type SpeechSegment,
} from '@/lib/articleSpeech'

const props = defineProps<{
  articleId: number | null
  /** 正文容器：朗读文本从它内部提取 */
  contentEl: HTMLElement | null
  /** 正文 HTML：换文章 / 正文重新渲染后用于复位朗读 */
  contentKey?: string
}>()

/** Chrome 的 speechSynthesis 有个已知问题：长文本连续播约 15 秒后会静默停住 */
const KEEP_ALIVE_INTERVAL = 12_000
/** cancel() 之后立刻 speak() 会偶发被丢弃，隔一小段再播 */
const RESTART_DELAY = 60
/** speak() 之后没任何动静时的兜底检查时机 */
const STUCK_CHECK_DELAY = 900

const RATE_STORAGE_KEY = 'noframe:listen:rate'
const VOICE_STORAGE_KEY = 'noframe:listen:voice'

const supported = isSpeechSupported()

const state = ref<'idle' | 'playing' | 'paused'>('idle')
/** 播放器浮条是否展开 */
const open = ref(false)
const segments = ref<SpeechSegment[]>([])
const totalChars = ref(0)
const completedChars = ref(0)
/** 当前段内已读字符（来自 onboundary 的 charIndex） */
const segmentOffset = ref(0)
const currentIndex = ref(-1)
const finished = ref(false)
const rateIndex = ref(1)
const voiceURI = ref('')
const voices = ref<SpeechSynthesisVoice[]>([])
const notice = ref('')

const active = computed(() => open.value)
const visible = computed(() => open.value && supported)

const rateLabel = computed(() => `${SPEECH_RATES[rateIndex.value] ?? 1}×`)

const voiceOptions = computed(() =>
  voices.value.map((voice) => ({
    value: voice.voiceURI,
    label: voice.lang ? `${voice.name} · ${voice.lang}` : voice.name,
  })),
)

const progress = computed(() => {
  if (!totalChars.value) return 0
  const played = completedChars.value + segmentOffset.value
  return Math.min(100, Math.max(0, (played / totalChars.value) * 100))
})

const progressLabel = computed(() => `${Math.round(progress.value)}%`)

const displaySentence = computed(() => {
  if (finished.value) return '朗读完毕'
  const current = segments.value[currentIndex.value]?.text
  if (current) return current
  return '准备朗读…'
})

const playLabel = computed(() => {
  if (state.value === 'playing') return '暂停朗读'
  if (state.value === 'paused') return '继续朗读'
  return finished.value ? '重新朗读' : '开始朗读'
})

/* ---------------- 播放控制内部状态 ---------------- */

let synth: SpeechSynthesis | null = null
/** 会话代号：cancel / 重播后旧 utterance 的回调一律作废 */
let session = 0
/** 暂停期间改了语速/音色：等继续播放时用新设置重播当前段 */
let restartOnResume = false
/** 同一段的自动重试次数，防止打转 */
let segmentAttempt = 0
let restartTimer: number | undefined
let stuckTimer: number | undefined
let keepAliveTimer: number | undefined
let noticeTimer: number | undefined
let voiceRestored = false

function getSynth(): SpeechSynthesis | null {
  if (!supported) return null
  if (!synth) {
    try {
      synth = window.speechSynthesis
    } catch {
      synth = null
    }
  }
  return synth
}

function clearRestartTimer() {
  if (restartTimer !== undefined) {
    window.clearTimeout(restartTimer)
    restartTimer = undefined
  }
}

function clearStuckTimer() {
  if (stuckTimer !== undefined) {
    window.clearTimeout(stuckTimer)
    stuckTimer = undefined
  }
}

function stopKeepAlive() {
  if (keepAliveTimer !== undefined) {
    window.clearInterval(keepAliveTimer)
    keepAliveTimer = undefined
  }
}

function cancelSynth() {
  const speech = getSynth()
  if (!speech) return
  try {
    speech.cancel()
  } catch {
    // 忽略：某些浏览器在语音引擎未就绪时会抛错
  }
}

function showNotice(message: string) {
  notice.value = message
  if (noticeTimer !== undefined) window.clearTimeout(noticeTimer)
  noticeTimer = window.setTimeout(() => {
    notice.value = ''
    noticeTimer = undefined
  }, 2600)
}

/* ---------------- 音色 ---------------- */

function loadVoices() {
  const speech = getSynth()
  if (!speech) return
  let all: SpeechSynthesisVoice[] = []
  try {
    all = speech.getVoices() ?? []
  } catch {
    all = []
  }
  const list = collectSpeechVoices(all)
  voices.value = list
  if (!list.length) return
  // 首次拿到音色列表时给个中文默认音色；用户手动选过（含「默认音色」）就不再覆盖
  if (!voiceRestored) {
    voiceRestored = true
    if (!voiceURI.value || !list.some((voice) => voice.voiceURI === voiceURI.value)) {
      voiceURI.value = list[0].voiceURI
    }
  }
}

function resolveVoice(): SpeechSynthesisVoice | null {
  const list = voices.value
  if (!list.length) return null
  if (voiceURI.value) {
    const picked = list.find((voice) => voice.voiceURI === voiceURI.value)
    if (picked) return picked
  }
  return null
}

function onVoiceChange(event: Event) {
  voiceURI.value = (event.target as HTMLSelectElement).value
  try {
    localStorage.setItem(VOICE_STORAGE_KEY, voiceURI.value)
  } catch {
    // 隐私模式下 localStorage 可能不可用
  }
  applyTimbreChange()
}

/* ---------------- 语速 ---------------- */

function cycleRate() {
  rateIndex.value = (rateIndex.value + 1) % SPEECH_RATES.length
  try {
    localStorage.setItem(RATE_STORAGE_KEY, String(SPEECH_RATES[rateIndex.value]))
  } catch {
    // 忽略存储失败
  }
  applyTimbreChange()
}

/** 语速 / 音色变化：播放中则从当前段重启让设置立刻生效；暂停中则等继续播放时生效 */
function applyTimbreChange() {
  if (!segments.value.length) return
  if (state.value === 'playing') {
    restartAt(Math.max(0, currentIndex.value))
    return
  }
  if (state.value === 'paused') restartOnResume = true
}

function restorePrefs() {
  try {
    const savedRate = Number(localStorage.getItem(RATE_STORAGE_KEY))
    const index = SPEECH_RATES.findIndex((rate) => rate === savedRate)
    if (index >= 0) rateIndex.value = index
    const savedVoice = localStorage.getItem(VOICE_STORAGE_KEY)
    if (savedVoice !== null) {
      voiceURI.value = savedVoice
      // 用户已经选过音色（含「默认音色」）：之后拿到音色列表时不要覆盖他的选择
      voiceRestored = true
    }
  } catch {
    // 忽略存储不可用
  }
}

/* ---------------- 逐段朗读 ---------------- */

function startKeepAlive() {
  stopKeepAlive()
  keepAliveTimer = window.setInterval(() => {
    if (state.value !== 'playing') return
    const speech = getSynth()
    if (!speech) return
    // 用户主动暂停时不要动它
    if (speech.paused) return
    if (!speech.speaking) return
    try {
      // Chrome 的经典兜底：pause + resume 让长时间朗读继续走下去
      speech.pause()
      speech.resume()
    } catch {
      // 忽略
    }
  }, KEEP_ALIVE_INTERVAL)
}

function scheduleStuckCheck(mySession: number, index: number) {
  clearStuckTimer()
  stuckTimer = window.setTimeout(() => {
    stuckTimer = undefined
    if (mySession !== session || state.value !== 'playing') return
    const speech = getSynth()
    if (!speech) return
    if (speech.paused) {
      // 被浏览器挂起了：先试着恢复
      try {
        speech.resume()
      } catch {
        // 忽略
      }
      return
    }
    if (speech.speaking || speech.pending) return
    if (segmentAttempt >= 1) return
    segmentAttempt += 1
    // 语音引擎没被唤醒：重播当前段（新会话，旧回调自动作废）
    restartAt(index, 80)
  }, STUCK_CHECK_DELAY)
}

function speak(mySession: number, index: number) {
  if (mySession !== session) return
  const speech = getSynth()
  const segment = segments.value[index]
  if (!speech || !segment) {
    finish()
    return
  }
  currentIndex.value = index
  completedChars.value = segment.start
  segmentOffset.value = 0
  state.value = 'playing'

  const utterance = new SpeechSynthesisUtterance(segment.text)
  utterance.lang = 'zh-CN'
  utterance.rate = SPEECH_RATES[rateIndex.value] ?? 1
  const voice = resolveVoice()
  if (voice) {
    utterance.voice = voice
    if (voice.lang) utterance.lang = voice.lang
  }

  utterance.onstart = () => {
    if (mySession !== session) return
    segmentAttempt = 0
  }
  utterance.onboundary = (event) => {
    if (mySession !== session) return
    if (typeof event.charIndex !== 'number') return
    segmentOffset.value = Math.min(Math.max(0, event.charIndex), segment.text.length)
  }
  utterance.onend = () => {
    if (mySession !== session) return
    completedChars.value = segment.end
    segmentOffset.value = 0
    // 同一会话内顺序播下一段
    speak(mySession, index + 1)
  }
  utterance.onerror = (event) => {
    if (mySession !== session) return
    const reason = event.error
    // 被 cancel / 打断：交给新的会话处理，不要在这里推进
    if (reason === 'interrupted' || reason === 'canceled') return
    // 其它错误：跳过这一段继续往下，别让整篇朗读断掉
    completedChars.value = segment.end
    segmentOffset.value = 0
    speak(mySession, index + 1)
  }

  try {
    speech.speak(utterance)
  } catch {
    // 少数浏览器在语音引擎尚未加载时会抛错：跳过该段
    completedChars.value = segment.end
    segmentOffset.value = 0
    window.setTimeout(() => {
      if (mySession === session) speak(mySession, index + 1)
    }, 0)
    return
  }
  scheduleStuckCheck(mySession, index)
}

/** 取消当前朗读并从指定段重新开始（语速/音色变化、暂停后重启都走这里） */
function restartAt(index: number, delay = RESTART_DELAY) {
  if (!supported) return
  const speech = getSynth()
  if (!speech) return
  session += 1
  const mySession = session
  cancelSynth()
  clearRestartTimer()
  clearStuckTimer()
  if (index >= segments.value.length) {
    finish()
    return
  }
  state.value = 'playing'
  finished.value = false
  currentIndex.value = index
  restartTimer = window.setTimeout(() => {
    restartTimer = undefined
    if (mySession !== session) return
    // 延迟期间被暂停：不要抢着开口，等继续播放时再重启这一段
    if (state.value === 'paused') return
    speak(mySession, index)
  }, Math.max(0, delay))
}

function finish() {
  session += 1
  clearRestartTimer()
  clearStuckTimer()
  stopKeepAlive()
  state.value = 'idle'
  finished.value = true
  restartOnResume = false
  segmentOffset.value = 0
  completedChars.value = totalChars.value
}

/* ---------------- 开始 / 暂停 / 停止 ---------------- */

function start() {
  if (!supported) {
    showNotice('当前浏览器不支持语音朗读')
    return
  }
  if (!getSynth()) {
    showNotice('当前浏览器不支持语音朗读')
    return
  }
  const text = extractReadableText(props.contentEl)
  const list = splitIntoSegments(text)
  if (!list.length) {
    showNotice('没有找到可朗读的正文')
    return
  }
  segments.value = list
  totalChars.value = list[list.length - 1]?.end ?? 0
  completedChars.value = 0
  segmentOffset.value = 0
  currentIndex.value = 0
  finished.value = false
  restartOnResume = false
  segmentAttempt = 0
  open.value = true
  restartAt(0, 0)
  startKeepAlive()
}

function pause() {
  const speech = getSynth()
  if (!speech || state.value !== 'playing') return
  state.value = 'paused'
  try {
    speech.pause()
  } catch {
    // 忽略
  }
}

function resume() {
  const speech = getSynth()
  if (!speech || state.value !== 'paused') return
  state.value = 'playing'
  // 暂停期间改过语速/音色：重播当前段让设置生效
  if (restartOnResume) {
    restartOnResume = false
    restartAt(Math.max(0, currentIndex.value))
    return
  }
  // 语音队列里其实没有内容（pause 抢在 speak 之前 / 队列被丢弃）：从当前段重新开始，避免卡死
  if (!speech.speaking && !speech.pending) {
    restartAt(Math.max(0, currentIndex.value))
    return
  }
  try {
    speech.resume()
  } catch {
    // 忽略
  }
  // 部分浏览器 pause 后 resume 不生效，稍后再兜一次
  window.setTimeout(() => {
    if (state.value !== 'playing') return
    const current = getSynth()
    if (!current || !current.paused) return
    try {
      current.resume()
    } catch {
      // 忽略
    }
  }, 260)
}

function togglePlay() {
  if (!supported) {
    showNotice('当前浏览器不支持语音朗读')
    return
  }
  if (!open.value || state.value === 'idle') {
    start()
    return
  }
  if (state.value === 'playing') {
    pause()
    return
  }
  resume()
}

/** 文章页操作区的按钮：未展开则开始朗读，已展开则等同播放/暂停 */
function handleTrigger() {
  if (!supported) {
    showNotice('当前浏览器不支持语音朗读')
    return
  }
  if (!open.value) {
    start()
    return
  }
  togglePlay()
}

/** 停止：cancel 掉语音并把进度复位，播放器保留在界面上方便重新播放 */
function stop() {
  session += 1
  cancelSynth()
  clearRestartTimer()
  clearStuckTimer()
  stopKeepAlive()
  state.value = 'idle'
  finished.value = false
  restartOnResume = false
  segmentAttempt = 0
  currentIndex.value = -1
  completedChars.value = 0
  segmentOffset.value = 0
}

/** 关闭：停止 + 收起播放器 + 清掉朗读队列 */
function close() {
  stop()
  open.value = false
  segments.value = []
  totalChars.value = 0
}

function handlePageHide() {
  if (open.value) close()
  else stop()
}

/* ---------------- 生命周期 ---------------- */

watch(
  () => props.articleId,
  () => handlePageHide(),
)

watch(
  () => props.contentKey,
  () => handlePageHide(),
)

onMounted(() => {
  restorePrefs()
  if (!supported) return
  const speech = getSynth()
  loadVoices()
  if (speech) {
    if (typeof speech.addEventListener === 'function') {
      speech.addEventListener('voiceschanged', loadVoices)
    } else {
      speech.onvoiceschanged = loadVoices
    }
  }
  window.addEventListener('pagehide', handlePageHide)
})

onBeforeUnmount(() => {
  handlePageHide()
  const speech = getSynth()
  if (speech) {
    if (typeof speech.removeEventListener === 'function') {
      speech.removeEventListener('voiceschanged', loadVoices)
    } else if (speech.onvoiceschanged === loadVoices) {
      speech.onvoiceschanged = null
    }
  }
  window.removeEventListener('pagehide', handlePageHide)
  if (noticeTimer !== undefined) {
    window.clearTimeout(noticeTimer)
    noticeTimer = undefined
  }
})
</script>

<style scoped>
/* 触发按钮：与文章页 .interaction-btn 同一套视觉（该按钮由本组件渲染，样式需自带） */
.listen-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.55);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}
.listen-trigger:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.listen-trigger.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.55);
  background: rgb(var(--acid-rgb) / 0.07);
}
.listen-trigger.speaking svg {
  animation: listen-pulse 1.8s ease-in-out infinite;
}
@keyframes listen-pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.45;
  }
}

/* 底部播放浮条 */
.listen-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 24px;
  z-index: 880;
  width: min(500px, calc(100vw - 32px));
  margin: 0 auto;
  padding: 12px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 14px;
  background: rgb(var(--surface-rgb) / 0.97);
  box-shadow: 0 24px 60px -26px rgb(0 0 0 / 0.65);
  backdrop-filter: blur(14px);
  color: rgb(var(--paper-rgb) / 0.8);
}
.listen-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.listen-row + .listen-row {
  margin-top: 10px;
}
.listen-play {
  display: grid;
  flex: none;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  cursor: pointer;
  transition: transform 0.15s ease, background 0.2s;
}
.listen-play:hover {
  transform: scale(1.06);
}
.listen-play:active {
  transform: scale(0.96);
}
.listen-stop,
.listen-close {
  display: grid;
  flex: none;
  place-items: center;
  width: 30px;
  height: 30px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  border-radius: 6px;
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.5);
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s;
}
.listen-stop:hover,
.listen-close:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.listen-info {
  flex: 1;
  min-width: 0;
}
.listen-sentence {
  margin: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 12.5px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.72);
}
.listen-options {
  flex-wrap: wrap;
  gap: 8px;
}
.listen-progress {
  flex: 1 1 88px;
  min-width: 60px;
  height: 4px;
  border-radius: 999px;
  background: rgb(var(--paper-rgb) / 0.12);
  overflow: hidden;
}
.listen-progress-bar {
  height: 100%;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  transition: width 0.2s linear;
}
.listen-percent {
  flex: none;
  min-width: 30px;
  text-align: right;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.45);
}
.listen-rate {
  display: inline-flex;
  flex: none;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  border-radius: 6px;
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.6);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s;
}
.listen-rate:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.listen-voice-wrap {
  display: inline-flex;
  flex: 1 1 130px;
  align-items: center;
  gap: 6px;
  min-width: 0;
  color: rgb(var(--paper-rgb) / 0.45);
}
.listen-voice {
  flex: 1;
  min-width: 0;
  max-width: 200px;
  padding: 4px 6px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  border-radius: 6px;
  background: rgb(var(--surface-3-rgb));
  color: rgb(var(--paper-rgb) / 0.65);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  cursor: pointer;
}
.listen-voice:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.listen-voice:focus-visible,
.listen-rate:focus-visible,
.listen-play:focus-visible,
.listen-stop:focus-visible,
.listen-close:focus-visible,
.listen-trigger:focus-visible {
  outline: 1px solid rgb(var(--acid-rgb) / 0.7);
  outline-offset: 2px;
}

/* 轻提示 */
.listen-notice {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 96px;
  z-index: 890;
  width: fit-content;
  max-width: calc(100vw - 32px);
  margin: 0 auto;
  padding: 8px 16px;
  border: 1px solid rgb(var(--ember-rgb) / 0.45);
  border-radius: 999px;
  background: rgb(var(--surface-rgb) / 0.97);
  color: rgb(var(--paper-rgb) / 0.78);
  font-size: 12px;
  box-shadow: 0 18px 40px -22px rgb(0 0 0 / 0.6);
}

.listen-bar-enter-active,
.listen-bar-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}
.listen-bar-enter-from,
.listen-bar-leave-to {
  opacity: 0;
  transform: translateY(16px);
}
.listen-fade-enter-active,
.listen-fade-leave-active {
  transition: opacity 0.2s ease;
}
.listen-fade-enter-from,
.listen-fade-leave-to {
  opacity: 0;
}

@media (max-width: 640px) {
  .listen-bar {
    bottom: 0;
    width: 100%;
    padding-bottom: calc(12px + env(safe-area-inset-bottom, 0px));
    border-radius: 14px 14px 0 0;
    border-bottom: 0;
  }
  .listen-voice {
    max-width: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .listen-trigger.speaking svg {
    animation: none;
  }
  .listen-bar-enter-active,
  .listen-bar-leave-active,
  .listen-fade-enter-active,
  .listen-fade-leave-active {
    transition: none;
  }
}
</style>
