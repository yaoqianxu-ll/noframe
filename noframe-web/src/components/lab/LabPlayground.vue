<template>
  <section class="lab-playground" :class="{ compact }">
    <header class="pg-head">
      <div class="pg-title">
        <p class="eyebrow">INTERACTIVE LAB</p>
        <h3>{{ title || '交互实验' }}</h3>
        <p>{{ summary }}</p>
      </div>
      <div class="pg-actions">
        <button type="button" class="pg-btn" :disabled="!alive" @click="reload">重新运行</button>
        <button type="button" class="pg-btn" @click="copyEmbed">{{ copied ? '已复制' : '复制嵌入码' }}</button>
        <a v-if="compact" class="pg-link" :href="`/lab/${slug}`" target="_blank" rel="noopener">在实验室打开 →</a>
      </div>
    </header>

    <div class="pg-body" :class="{ 'with-params': params.length }">
      <div class="pg-stage">
        <div class="pg-frame-wrap" :style="{ height: `${height}px` }">
          <iframe
            v-if="alive"
            ref="iframeEl"
            class="pg-frame"
            :title="`${title || '交互实验'} · ${slug}`"
            sandbox="allow-scripts"
            referrerpolicy="no-referrer"
            :srcdoc="srcdoc"
            @load="onFrameLoad"
          />
          <div v-else class="pg-overlay">
            <p class="eyebrow">{{ status === 'timeout' ? 'RUN TIMEOUT' : 'RUN STOPPED' }}</p>
            <h4>{{ status === 'timeout' ? '实验超时，已强制终止' : '实验已停止' }}</h4>
            <p>{{ timeoutReason }}</p>
            <button type="button" class="pg-btn primary" @click="reload">重新运行</button>
          </div>
          <div v-if="alive && status === 'loading'" class="pg-loading">
            <span class="pulse" />
            正在初始化实验沙箱…
          </div>
        </div>

        <div class="pg-log-head">
          <button type="button" class="pg-log-toggle" @click="showLogs = !showLogs">
            {{ showLogs ? '收起运行日志' : `运行日志（${logs.length}）` }}
          </button>
          <button type="button" class="pg-log-clear" @click="logs.splice(0)">清空</button>
        </div>
        <div v-if="showLogs" class="pg-logs">
          <p v-if="logs.length === 0" class="pg-log-empty">暂无日志。实验中的 console.log / 警告 / 错误会显示在这里。</p>
          <p v-for="(entry, index) in logs" :key="index" class="pg-log-line" :class="entry.level">
            <span>{{ entry.time }}</span>
            <strong>{{ entry.level.toUpperCase() }}</strong>
            <em>{{ entry.message }}</em>
          </p>
        </div>
      </div>

      <aside v-if="params.length" class="pg-params">
        <div class="pg-params-head">
          <p class="eyebrow">PARAMETERS</p>
          <button type="button" class="pg-reset" @click="resetParams">重置</button>
        </div>
        <label v-for="param in params" :key="param.key" class="pg-field">
          <span>{{ param.label }}</span>
          <template v-if="param.type === 'range'">
            <input
              v-model.number="paramValues[param.key]"
              type="range"
              :min="param.min ?? 0"
              :max="param.max ?? 100"
              :step="param.step ?? 1"
              @input="scheduleSync"
            />
            <small>{{ paramValues[param.key] }}</small>
          </template>
          <input
            v-else-if="param.type === 'number'"
            v-model.number="paramValues[param.key]"
            type="number"
            :min="param.min ?? undefined"
            :max="param.max ?? undefined"
            :step="param.step ?? undefined"
            @change="scheduleSync"
          />
          <input
            v-else-if="param.type === 'color'"
            v-model="paramValues[param.key]"
            type="color"
            @input="scheduleSync"
          />
          <select
            v-else-if="param.type === 'select'"
            v-model="paramValues[param.key]"
            @change="scheduleSync"
          >
            <option v-for="option in param.options || []" :key="option" :value="option">{{ option }}</option>
          </select>
          <label v-else-if="param.type === 'checkbox'" class="pg-check">
            <input v-model="paramValues[param.key]" type="checkbox" @change="scheduleSync" />
            <span>{{ paramValues[param.key] ? '开启' : '关闭' }}</span>
          </label>
          <input
            v-else
            v-model="paramValues[param.key]"
            type="text"
            @input="scheduleSync"
          />
        </label>
        <p class="pg-params-hint">参数会实时发送给实验；若实验未监听，可点击「重新运行」。</p>
      </aside>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import type { LabDemoConfig, LabDemoParam } from '@/api/content'

const props = defineProps<{
  slug: string
  title?: string
  summary?: string
  runtime: 'EXTERNAL' | 'HTML' | 'WASM'
  demo: LabDemoConfig
  compact?: boolean
}>()

interface LogEntry {
  time: string
  level: 'log' | 'info' | 'warn' | 'error'
  message: string
}

const DEPENDENCIES: Record<string, string> = {
  p5: 'https://cdn.jsdelivr.net/npm/p5@1.9.4/lib/p5.min.js',
  three: 'https://cdn.jsdelivr.net/npm/three@0.158.0/build/three.min.js',
  d3: 'https://cdn.jsdelivr.net/npm/d3@7.9.0/dist/d3.min.js',
  chartjs: 'https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js',
  matter: 'https://cdn.jsdelivr.net/npm/matter-js@0.19.0/build/matter.min.js',
}

const iframeEl = ref<HTMLIFrameElement | null>(null)
const alive = ref(true)
const status = ref<'loading' | 'ready' | 'timeout' | 'stopped'>('loading')
const timeoutReason = ref('实验进程长时间无响应，已被浏览器强制卸载。')
const logs = ref<LogEntry[]>([])
const showLogs = ref(!props.compact)
const height = ref(clamp(props.demo.height ?? (props.compact ? 320 : 420), 220, 760))
const paramValues = reactive<Record<string, unknown>>({})
const copied = ref(false)
const channel = ref(newChannel())
const runKey = ref(0)
let initialParams: Record<string, unknown> = {}

let readyTimer: number | undefined
let watchdog: number | undefined
let syncTimer: number | undefined
let lastTick = Date.now()

const params = computed<LabDemoParam[]>(() => props.demo.params ?? [])
const timeoutMs = computed(() => clamp(props.demo.timeoutMs ?? 5000, 1000, 15000))

const srcdoc = computed(() => {
  // runKey 用来触发重新构建 iframe，依赖收集
  void runKey.value
  return buildDocument()
})

watch(
  () => props.demo,
  () => {
    resetParams()
    reload()
  },
  { deep: true },
)

function resetParams() {
  for (const key of Object.keys(paramValues)) {
    delete paramValues[key]
  }
  for (const param of params.value) {
    paramValues[param.key] = defaultParamValue(param)
  }
}

function snapshotParams() {
  const values: Record<string, unknown> = {}
  for (const param of params.value) {
    values[param.key] = paramValues[param.key]
  }
  return values
}

function scheduleSync() {
  if (!alive.value) return
  window.clearTimeout(syncTimer)
  syncTimer = window.setTimeout(() => {
    iframeEl.value?.contentWindow?.postMessage(
      { channel: channel.value, type: 'params', params: snapshotParams() },
      '*',
    )
  }, 120)
}

function buildDocument() {
  const dependencies = (props.demo.dependencies ?? [])
    .map((key) => DEPENDENCIES[key])
    .filter((url): url is string => Boolean(url))
  const execution = props.demo.execution === 'main' ? 'main' : 'worker'
  let connectSrc = "'none'"
  if (props.runtime === 'WASM' && props.demo.wasmUrl) {
    try {
      connectSrc = new URL(props.demo.wasmUrl).origin
    } catch {
      connectSrc = "'none'"
    }
  }
  const csp = [
    "default-src 'none'",
    `script-src 'unsafe-inline' 'unsafe-eval' 'wasm-unsafe-eval' https://cdn.jsdelivr.net${execution === 'worker' ? ' blob:' : ''}`,
    "style-src 'unsafe-inline'",
    'img-src data: blob: https:',
    'font-src data: https://cdn.jsdelivr.net',
    `connect-src ${connectSrc}`,
    "media-src 'none'",
    "frame-src 'none'",
    execution === 'worker' ? "worker-src blob:" : "worker-src 'none'",
    "base-uri 'none'",
    "form-action 'none'",
  ].join('; ')
  return execution === 'worker'
    ? buildWorkerDocument(dependencies, csp)
    : buildMainDocument(dependencies, csp)
}

function buildMainDocument(dependencies: string[], csp: string) {
  const bootstrap = `
(function(){
  const CHANNEL = ${safeJson(channel.value)};
  const PARAMS = ${safeJson(initialParams)};
  window.__LAB_PARAMS__ = PARAMS;
  const send = (type, payload) => {
    try { parent.postMessage(Object.assign({ channel: CHANNEL, type: type }, payload || {}), '*'); } catch (e) {}
  };
  const text = (args) => args.map((value) => {
    if (typeof value === 'string') return value;
    try { return JSON.stringify(value); } catch (e) { return String(value); }
  }).join(' ');
  ['log', 'info', 'warn', 'error'].forEach((level) => {
    const original = console[level].bind(console);
    console[level] = (...args) => { original(...args); send('log', { level: level, message: text(args) }); };
  });
  window.addEventListener('error', (event) => send('log', { level: 'error', message: event.message || '脚本错误' }));
  window.addEventListener('unhandledrejection', (event) => send('log', { level: 'error', message: String(event.reason || '未处理的 Promise 错误') }));
  window.addEventListener('message', (event) => {
    const data = event.data;
    if (!data || data.channel !== CHANNEL || data.type !== 'params') return;
    const params = data.params || {};
    window.__LAB_PARAMS__ = params;
    window.dispatchEvent(new CustomEvent('lab:params', { detail: params }));
    if (typeof window.__LAB_UPDATE__ === 'function') {
      try { window.__LAB_UPDATE__(params); } catch (error) { send('log', { level: 'error', message: String(error && error.message || error) }); }
    }
  });
  const measure = () => {
    const height = Math.max(document.documentElement.scrollHeight, document.body ? document.body.scrollHeight : 0);
    send('resize', { height: height });
  };
  window.addEventListener('load', () => {
    send('ready', {});
    measure();
    if (window.ResizeObserver) {
      new ResizeObserver(measure).observe(document.documentElement);
    }
  });
  setInterval(() => send('tick', {}), 500);
  const WASM_URL = ${safeJson(props.runtime === 'WASM' ? props.demo.wasmUrl || '' : '')};
  if (WASM_URL) {
    window.__LAB_WASM_READY__ = fetch(WASM_URL)
      .then((response) => {
        if (!response.ok) throw new Error('HTTP ' + response.status);
        return response.arrayBuffer();
      })
      .then((bytes) => WebAssembly.instantiate(bytes, window.__LAB_WASM_IMPORTS__ || {}))
      .then((result) => {
        window.__LAB_WASM__ = result.instance;
        send('log', { level: 'info', message: 'WASM 已加载' });
        return result.instance;
      })
      .catch((error) => {
        send('log', { level: 'error', message: 'WASM 加载失败：' + String(error && error.message || error) });
        return null;
      });
  } else {
    window.__LAB_WASM_READY__ = Promise.resolve(null);
  }
})();
`
  const scripts = dependencies.map((url) => `<script src="${url}">${SCRIPT_CLOSE}`).join('')
  return pageShell(csp, props.demo, `${props.demo.html || ''}
${scripts}
<script>${escapeScript(bootstrap)}${SCRIPT_CLOSE}
<script>${escapeScript(props.demo.js || '')}${SCRIPT_CLOSE}`)
}

function buildWorkerDocument(dependencies: string[], csp: string) {
  const workerSource = buildWorkerSource(dependencies)
  const shell = `
(function(){
  const CHANNEL = ${safeJson(channel.value)};
  const PARAMS = ${safeJson(initialParams)};
  const TIMEOUT = ${timeoutMs.value};
  const root = document.getElementById('root');
  const canvas = document.getElementById('lab-canvas');
  const send = (type, payload) => {
    try { parent.postMessage(Object.assign({ channel: CHANNEL, type: type }, payload || {}), '*'); } catch (e) {}
  };
  const text = (args) => args.map((value) => {
    if (typeof value === 'string') return value;
    try { return JSON.stringify(value); } catch (e) { return String(value); }
  }).join(' ');
  const log = (level, message) => send('log', { level: level, message: message });
  ['log', 'info', 'warn', 'error'].forEach((level) => {
    const original = console[level].bind(console);
    console[level] = (...args) => { original(...args); log(level, text(args)); };
  });
  window.addEventListener('error', (event) => log('error', event.message || '脚本错误'));
  window.addEventListener('unhandledrejection', (event) => log('error', String(event.reason || '未处理的 Promise 错误')));
  const measure = () => {
    const height = Math.max(document.documentElement.scrollHeight, document.body ? document.body.scrollHeight : 0);
    send('resize', { height: height });
  };
  let worker = null;
  let stopped = false;
  let lastTick = Date.now();
  try {
    const blob = new Blob([${safeJson(workerSource)}], { type: 'text/javascript' });
    worker = new Worker(URL.createObjectURL(blob));
    worker.onmessage = (event) => {
      const data = event.data || {};
      if (data.type === 'tick') { lastTick = Date.now(); return; }
      if (data.type === 'log') { send('log', data); return; }
      if (data.type === 'html') { root.innerHTML = data.html || ''; measure(); return; }
      if (data.type === 'ready') { send('ready', {}); return; }
    };
    worker.onerror = (event) => log('error', 'Worker 错误：' + (event.message || '未知错误'));
    const offscreen = canvas && canvas.transferControlToOffscreen ? canvas.transferControlToOffscreen() : null;
    worker.postMessage({ type: 'init', params: PARAMS, canvas: offscreen }, offscreen ? [offscreen] : []);
  } catch (error) {
    log('error', '实验 Worker 启动失败：' + String(error && error.message || error));
  }
  window.addEventListener('message', (event) => {
    const data = event.data;
    if (!data || data.channel !== CHANNEL || data.type !== 'params') return;
    if (worker) worker.postMessage({ type: 'params', params: data.params || {} });
  });
  setInterval(() => {
    if (stopped) return;
    if (Date.now() - lastTick > TIMEOUT) {
      stopped = true;
      if (worker) worker.terminate();
      log('warn', '实验 Worker 超过 ' + TIMEOUT + 'ms 无响应，已强制终止');
      send('worker.stopped', {});
    }
  }, 500);
  setInterval(() => { if (!stopped) send('tick', {}); }, 500);
  window.addEventListener('load', () => {
    send('ready', {});
    measure();
    if (window.ResizeObserver) {
      new ResizeObserver(measure).observe(document.documentElement);
    }
  });
})();
`
  const staticHtml = (props.demo.html || '').replace(/<script[\s\S]*?<\/script>/gi, '')
  return pageShell(csp, props.demo, `<div id="root">${staticHtml}</div>
<canvas id="lab-canvas"></canvas>
<script>${escapeScript(shell)}${SCRIPT_CLOSE}`)
}

function buildWorkerSource(dependencies: string[]) {
  const imports = dependencies.map((url) =>
    `try { importScripts(${safeJson(url)}); } catch (error) { console.error('依赖加载失败：${url}'); }`).join('\n')
  return `
let __LAB_PARAMS__ = {};
let __LAB_CANVAS__ = null;
let __labResolveReady;
let __labResolveCanvas;
self.__LAB_READY__ = new Promise((resolve) => { __labResolveReady = resolve; });
self.__LAB_CANVAS_READY__ = new Promise((resolve) => { __labResolveCanvas = resolve; });
const send = (type, payload) => {
  try { self.postMessage(Object.assign({ type: type }, payload || {})); } catch (e) {}
};
self.setHtml = (html) => send('html', { html: html });
const text = (args) => args.map((value) => {
  if (typeof value === 'string') return value;
  try { return JSON.stringify(value); } catch (e) { return String(value); }
}).join(' ');
['log', 'info', 'warn', 'error'].forEach((level) => {
  const original = console[level].bind(console);
  console[level] = (...args) => { original(...args); send('log', { level: level, message: text(args) }); };
});
self.addEventListener('error', (event) => send('log', { level: 'error', message: event.message || 'Worker 脚本错误' }));
self.addEventListener('unhandledrejection', (event) => send('log', { level: 'error', message: String(event.reason || '未处理的 Promise 错误') }));
self.addEventListener('message', (event) => {
  const data = event.data || {};
  if (data.type === 'init') {
    __LAB_PARAMS__ = data.params || {};
    self.__LAB_PARAMS__ = __LAB_PARAMS__;
    if (data.canvas) { __LAB_CANVAS__ = data.canvas; self.__LAB_CANVAS__ = data.canvas; }
    __labResolveCanvas(__LAB_CANVAS__);
    __labResolveReady({ params: __LAB_PARAMS__, canvas: __LAB_CANVAS__ });
    send('ready', {});
    return;
  }
  if (data.type === 'params') {
    __LAB_PARAMS__ = data.params || {};
    self.__LAB_PARAMS__ = __LAB_PARAMS__;
    self.dispatchEvent(new Event('lab:params'));
    if (typeof self.__LAB_UPDATE__ === 'function') {
      try { self.__LAB_UPDATE__(__LAB_PARAMS__); } catch (error) { console.error(String(error && error.message || error)); }
    }
  }
});
setInterval(() => send('tick', {}), 500);
${imports}
const WASM_URL = ${safeJson(props.runtime === 'WASM' ? props.demo.wasmUrl || '' : '')};
self.__LAB_WASM_READY__ = WASM_URL ? fetch(WASM_URL)
  .then((response) => { if (!response.ok) throw new Error('HTTP ' + response.status); return response.arrayBuffer(); })
  .then((bytes) => WebAssembly.instantiate(bytes, self.__LAB_WASM_IMPORTS__ || {}))
  .then((result) => { self.__LAB_WASM__ = result.instance; send('log', { level: 'info', message: 'WASM 已加载' }); return result.instance; })
  .catch((error) => { send('log', { level: 'error', message: 'WASM 加载失败：' + String(error && error.message || error) }); return null; })
  : Promise.resolve(null);
${props.demo.js || ''}
`
}

function pageShell(csp: string, demo: LabDemoConfig, body: string) {
  return `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="${csp}">
<style>html,body{margin:0;padding:0;height:100%;background:#0d0d0f;color:#f2efe9;font-family:ui-sans-serif,system-ui,'PingFang SC','Microsoft YaHei',sans-serif;}*,*::before,*::after{box-sizing:border-box}#root{position:relative;z-index:1;min-height:100%;}#lab-canvas{position:absolute;inset:0;width:100%;height:100%;z-index:0;display:block;}</style>
<style>${escapeStyle(demo.css || '')}</style>
</head><body>
${body}
</body></html>`
}

function pushLog(level: LogEntry['level'], message: string) {
  const now = new Date()
  const time = [now.getHours(), now.getMinutes(), now.getSeconds()]
    .map((value) => String(value).padStart(2, '0')).join(':')
  logs.value.push({ time, level, message: String(message).slice(0, 2000) })
  if (logs.value.length > 80) {
    logs.value.splice(0, logs.value.length - 80)
  }
}

function onMessage(event: MessageEvent) {
  if (event.source !== iframeEl.value?.contentWindow) return
  const data = event.data as { channel?: string; type?: string; level?: LogEntry['level']; message?: string; height?: number } | null
  if (!data || data.channel !== channel.value) return
  if (data.type === 'ready') {
    status.value = 'ready'
    lastTick = Date.now()
    window.clearTimeout(readyTimer)
    armWatchdog()
    return
  }
  if (data.type === 'tick') {
    lastTick = Date.now()
    return
  }
  if (data.type === 'log') {
    pushLog(data.level === 'info' || data.level === 'warn' || data.level === 'error' ? data.level : 'log', data.message || '')
    return
  }
  if (data.type === 'resize') {
    const next = Number(data.height)
    if (Number.isFinite(next)) {
      height.value = clamp(next, 180, props.compact ? 560 : 900)
    }
  }
}

function onFrameLoad() {
  // ready 由沙箱内部主动上报；这里只作为兜底检查
  if (status.value === 'loading') {
    lastTick = Date.now()
  }
}

function armReadyTimer() {
  window.clearTimeout(readyTimer)
  readyTimer = window.setTimeout(() => {
    if (alive.value && status.value === 'loading') {
      timeoutReason.value = '实验初始化超过 8 秒仍未就绪，可能是依赖加载失败或脚本阻塞。'
      stop('timeout')
    }
  }, 8000)
}

function armWatchdog() {
  window.clearInterval(watchdog)
  watchdog = window.setInterval(() => {
    if (!alive.value || status.value !== 'ready') return
    if (Date.now() - lastTick > timeoutMs.value) {
      timeoutReason.value = `实验超过 ${timeoutMs.value} 毫秒没有心跳响应，可能陷入死循环或阻塞，已被强制卸载。`
      stop('timeout')
    }
  }, Math.max(250, Math.min(1000, Math.floor(timeoutMs.value / 4))))
}

function stop(reason: 'timeout' | 'stopped') {
  alive.value = false
  status.value = reason
  window.clearTimeout(readyTimer)
  window.clearInterval(watchdog)
  pushLog('warn', timeoutReason.value)
}

function reload() {
  initialParams = snapshotParams()
  window.clearTimeout(readyTimer)
  window.clearInterval(watchdog)
  logs.value = []
  status.value = 'loading'
  timeoutReason.value = '实验进程长时间无响应，已被浏览器强制卸载。'
  channel.value = newChannel()
  runKey.value += 1
  alive.value = true
  lastTick = Date.now()
  armReadyTimer()
}

async function copyEmbed() {
  try {
    await navigator.clipboard.writeText(`@lab(${props.slug})`)
    copied.value = true
    window.setTimeout(() => { copied.value = false }, 1600)
  } catch {
    pushLog('error', '复制失败，请手动复制 @lab(' + props.slug + ')')
  }
}

onMounted(() => {
  resetParams()
  window.addEventListener('message', onMessage)
  armReadyTimer()
})

onBeforeUnmount(() => {
  window.clearTimeout(readyTimer)
  window.clearInterval(watchdog)
  window.clearTimeout(syncTimer)
  window.removeEventListener('message', onMessage)
})

resetParams()
initialParams = snapshotParams()
</script>

<script lang="ts">
// 纯逻辑辅助函数放在普通 script 中，避免 setup 闭包意外暴露给模板
function clamp(value: number, min: number, max: number) {
  return Math.max(min, Math.min(max, value))
}

function newChannel() {
  return `lab-${Math.random().toString(36).slice(2)}-${Date.now().toString(36)}`
}

const SCRIPT_CLOSE = '</' + 'script>'

function escapeScript(value: string) {
  return value.replace(/<\/script/gi, '<\\/script')
}

function escapeStyle(value: string) {
  return value.replace(/<\/style/gi, '<\\/style')
}

function safeJson(value: unknown) {
  return JSON.stringify(value).replace(/</g, '\\u003c')
}

function defaultParamValue(param: LabDemoParam): unknown {
  if (param.defaultValue !== undefined && param.defaultValue !== null) {
    if (param.type === 'checkbox') {
      return param.defaultValue === true || param.defaultValue === 'true' || param.defaultValue === 1
    }
    if (param.type === 'number' || param.type === 'range') {
      return Number(param.defaultValue)
    }
    return String(param.defaultValue)
  }
  if (param.type === 'checkbox') return false
  if (param.type === 'number' || param.type === 'range') return param.min ?? 0
  if (param.type === 'color') return '#c8ff2e'
  if (param.type === 'select') return param.options?.[0] ?? ''
  return ''
}
</script>

<style scoped>
.lab-playground {
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
}
.pg-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 18px 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.pg-title h3 {
  margin: 6px 0 4px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
}
.pg-title p:last-child {
  margin: 0;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.45);
}
.pg-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.pg-btn {
  padding: 7px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.6);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  transition: all 0.2s;
}
.pg-btn:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.pg-btn.primary {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
.pg-btn:disabled {
  opacity: 0.4;
}
.pg-link {
  font-size: 10px;
  color: rgb(var(--acid-rgb));
}
.pg-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
}
.pg-body.with-params {
  grid-template-columns: minmax(0, 1fr) 240px;
}
.pg-stage {
  min-width: 0;
  padding: 14px;
}
.pg-frame-wrap {
  position: relative;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: #0d0d0f;
  transition: height 0.2s;
}
.pg-frame {
  width: 100%;
  height: 100%;
  border: 0;
  display: block;
  background: #0d0d0f;
}
.pg-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.5);
  background: #0d0d0f;
}
.pulse {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: rgb(var(--acid-rgb));
  animation: pulse 1.2s infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 0.25; transform: scale(0.85); }
  50% { opacity: 1; transform: scale(1.15); }
}
.pg-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  text-align: center;
}
.pg-overlay h4 {
  margin: 0;
  font-size: 16px;
}
.pg-overlay p {
  margin: 0 0 6px;
  max-width: 360px;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
}
.pg-log-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
}
.pg-log-toggle,
.pg-log-clear,
.pg-reset {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.45);
}
.pg-log-toggle:hover,
.pg-log-clear:hover,
.pg-reset:hover {
  color: rgb(var(--acid-rgb));
}
.pg-logs {
  margin-top: 8px;
  max-height: 160px;
  overflow: auto;
  padding: 8px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: #0d0d0f;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  line-height: 1.7;
}
.pg-log-empty {
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.35);
}
.pg-log-line {
  display: flex;
  gap: 8px;
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.6);
  word-break: break-word;
}
.pg-log-line span {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.3);
}
.pg-log-line strong {
  flex: none;
  font-weight: 500;
  color: #8fb4ff;
}
.pg-log-line.warn strong {
  color: rgb(var(--ember-rgb));
}
.pg-log-line.error strong {
  color: rgb(var(--ember-rgb));
}
.pg-log-line.error em {
  color: rgb(var(--ember-rgb));
}
.pg-log-line em {
  font-style: normal;
  white-space: pre-wrap;
}
.pg-params {
  padding: 14px;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.1);
  overflow: auto;
  max-height: 640px;
}
.pg-params-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.pg-field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  margin-bottom: 12px;
}
.pg-field > span {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.55);
}
.pg-field input:not([type='range']):not([type='checkbox']),
.pg-field select {
  width: 100%;
  height: 30px;
  padding: 0 8px;
  font-size: 11px;
  color: rgb(var(--paper-rgb));
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  outline: none;
}
.pg-field input[type='range'] {
  width: 100%;
  accent-color: rgb(var(--acid-rgb));
}
.pg-field small {
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb));
}
.pg-check {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.55);
}
.pg-params-hint {
  margin: 4px 0 0;
  font-size: 9px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.32);
}
@media (max-width: 860px) {
  .pg-body.with-params {
    grid-template-columns: 1fr;
  }
  .pg-params {
    border-left: 0;
    border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
    max-height: none;
  }
}
</style>
