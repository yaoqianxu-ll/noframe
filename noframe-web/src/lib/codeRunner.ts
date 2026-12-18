/**
 * 文章代码块「运行」能力。
 *
 * 设计要点：
 * - 代码在 `sandbox="allow-scripts"` 的 iframe 中执行（不含 allow-same-origin，保持隔离）。
 * - 通过 postMessage 把 console.* / 运行时错误回传父页面，展示在代码块下方的运行面板里。
 * - 运行面板由原生 DOM 创建，并插入到 `.code-block` 之后（文章正文通过 v-html 注入，
 *   面板作为其兄弟节点存在，正文重新渲染时会被自然清除）。
 *
 * 这个模块不依赖 Vue，可在事件委托的点击回调中直接调用 `handleRunButton`。
 */

const MESSAGE_SOURCE = 'noframe-code-run'
const RUNNABLE_LANGS = new Set(['js', 'javascript', 'html'])
const RUN_TIMEOUT = 5000

/** 可运行的代码语言判定，供渲染层与点击处理复用。 */
export function isRunnableLanguage(lang: string | undefined | null): boolean {
  return RUNNABLE_LANGS.has((lang || '').trim().toLowerCase())
}

interface PanelState {
  panel: HTMLElement
  output: HTMLElement
  status: HTMLElement
  timer: number | undefined
}

const registry = new Map<string, PanelState>()
let listenerAttached = false
let runSeq = 0

/** 注入到 iframe 的“探针”脚本：接管 console 与错误，回传父页面。 */
function interceptorSource(runId: string): string {
  return [
    '(function () {',
    `  var runId = ${JSON.stringify(runId)};`,
    '  function serialize(value) {',
    '    try {',
    "      if (typeof value === 'string') return value;",
    "      if (value instanceof Error) return value.stack || (value.name + ': ' + value.message);",
    "      if (typeof value === 'undefined') return 'undefined';",
    "      if (typeof value === 'function') return value.toString();",
    "      if (typeof value === 'symbol') return value.toString();",
    "      if (typeof value === 'bigint') return value.toString();",
    "      if (value === null) return 'null';",
    "      if (typeof value === 'object') return JSON.stringify(value, null, 2);",
    '      return String(value);',
    '    } catch (err) {',
    "      try { return String(value); } catch (e) { return '[无法显示的值]'; }",
    '    }',
    '  }',
    '  function send(level, args) {',
    '    var text;',
    '    try {',
    "      text = Array.prototype.map.call(args, serialize).join(' ');",
    '    } catch (e) {',
    "      text = '[输出解析失败]';",
    '    }',
    '    try {',
    `      parent.postMessage({ source: ${JSON.stringify(MESSAGE_SOURCE)}, runId: runId, level: level, text: text }, '*');`,
    '    } catch (e) {}',
    '  }',
    '  window.__nfRunSend = send;',
    "  var levels = ['log', 'info', 'warn', 'error', 'debug'];",
    '  for (var i = 0; i < levels.length; i++) {',
    '    (function (level) {',
    "      var original = typeof console[level] === 'function' ? console[level].bind(console) : function () {};",
    '      console[level] = function () {',
    '        send(level, arguments);',
    '        try { original.apply(console, arguments); } catch (e) {}',
    '      };',
    '    })(levels[i]);',
    '  }',
    '  window.onerror = function (message, source, lineno, colno, error) {',
    "    var detail = (error && (error.stack || error.message)) || (message + (lineno ? ' (第 ' + lineno + ' 行)' : ''));",
    "    send('error', [detail]);",
    '    return true;',
    '  };',
    "  window.addEventListener('unhandledrejection', function (event) {",
    "    send('error', ['未处理的 Promise 拒绝：' + serialize(event.reason)]);",
    '  });',
    '  // 页面加载完成即视为一次运行结束（html 场景用于收敛“无输出”状态）',
    "  window.addEventListener('load', function () {",
    `    try { parent.postMessage({ source: ${JSON.stringify(MESSAGE_SOURCE)}, runId: runId, level: 'done', text: '' }, '*'); } catch (e) {}`,
    '  });',
    '  try {',
    `    parent.postMessage({ source: ${JSON.stringify(MESSAGE_SOURCE)}, runId: runId, level: 'ready', text: '' }, '*');`,
    '  } catch (e) {}',
    '})();',
  ].join('\n')
}

/** 防止用户代码里的 </script> 提前闭合注入的脚本块。 */
function escapeScript(code: string): string {
  return code.replace(/<\/script/gi, '<\\/script')
}

function buildJsDoc(code: string, runId: string): string {
  const safeCode = escapeScript(code)
  return [
    '<!DOCTYPE html><html><head><meta charset="utf-8">',
    '<script>' + interceptorSource(runId) + '</scr' + 'ipt>',
    '</head><body><script>',
    'try {',
    '  (function () {',
    safeCode,
    '  })();',
    '} catch (e) {',
    "  if (window.__nfRunSend) window.__nfRunSend('error', [e]);",
    '}',
    '</scr' + 'ipt></body></html>',
  ].join('\n')
}

function buildHtmlDoc(html: string, runId: string): string {
  const interceptor = '<script>' + interceptorSource(runId) + '</scr' + 'ipt>'
  // 注意：用 `<head(\s[^>]*)?>` 而不是 `<head[^>]*>`，避免误匹配 <header>
  const headRe = /<head(\s[^>]*)?>/i
  const htmlRe = /<html(\s[^>]*)?>/i
  if (headRe.test(html)) {
    return html.replace(headRe, (match) => match + interceptor)
  }
  if (htmlRe.test(html)) {
    return html.replace(htmlRe, (match) => match + '<head><meta charset="utf-8">' + interceptor + '</head>')
  }
  return '<!DOCTYPE html><html><head><meta charset="utf-8">' + interceptor + '</head><body>' + html + '</body></html>'
}

function appendLine(output: HTMLElement, level: string, text: string) {
  const placeholder = output.querySelector('[data-placeholder]')
  if (placeholder) {
    placeholder.remove()
  }
  const line = document.createElement('div')
  line.className = 'code-run-line'
  line.dataset.level = level
  line.textContent = text
  output.appendChild(line)
  output.scrollTop = output.scrollHeight
}

function clearTimer(state: PanelState) {
  if (state.timer !== undefined) {
    window.clearTimeout(state.timer)
    state.timer = undefined
  }
}

function markDone(state: PanelState) {
  clearTimer(state)
  if (state.status.dataset.state !== 'running') {
    return
  }
  state.status.dataset.state = 'done'
  state.status.textContent = ''
  if (!state.output.querySelector('.code-run-line')) {
    const placeholder = document.createElement('div')
    placeholder.className = 'code-run-line'
    placeholder.dataset.level = 'muted'
    placeholder.dataset.placeholder = '1'
    placeholder.textContent = '（无输出）'
    state.output.appendChild(placeholder)
  }
}

function onWindowMessage(event: MessageEvent) {
  const data = event.data as
    | { source?: string; runId?: string; level?: string; text?: string }
    | null
  if (!data || data.source !== MESSAGE_SOURCE || !data.runId) {
    return
  }
  const state = registry.get(data.runId)
  if (!state) {
    return
  }
  if (data.level === 'ready') {
    return
  }
  if (data.level === 'done') {
    markDone(state)
    return
  }
  clearTimer(state)
  state.status.dataset.state = 'done'
  state.status.textContent = ''
  appendLine(state.output, String(data.level || 'log'), String(data.text ?? ''))
}

function attachListener() {
  if (listenerAttached) {
    return
  }
  window.addEventListener('message', onWindowMessage)
  listenerAttached = true
}

function findRunButton(panel: HTMLElement): HTMLButtonElement | null {
  const block = panel.previousElementSibling as HTMLElement | null
  return block?.querySelector<HTMLButtonElement>('.code-run') ?? null
}

function collapsePanel(panel: HTMLElement) {
  panel.classList.remove('is-open')
  const button = findRunButton(panel)
  if (button) {
    button.textContent = '运行'
    button.classList.remove('is-active')
  }
}

function runPanel(panel: HTMLElement, code: string, lang: string) {
  const output = panel.querySelector<HTMLElement>('[data-output]')
  const status = panel.querySelector<HTMLElement>('[data-status]')
  if (!output || !status) {
    return
  }

  // 清理同一面板上一次运行的计时器与注册项
  const previousId = panel.dataset.runId
  if (previousId) {
    const prev = registry.get(previousId)
    if (prev) {
      clearTimer(prev)
    }
    registry.delete(previousId)
  }

  const runId = `nfrun-${++runSeq}-${Date.now().toString(36)}`
  panel.dataset.runId = runId
  panel.dataset.code = code
  panel.dataset.lang = lang

  output.innerHTML = ''
  status.dataset.state = 'running'
  status.textContent = '运行中…'

  panel.querySelector('.code-run-frame')?.remove()
  const frame = document.createElement('iframe')
  frame.className = 'code-run-frame ' + (lang === 'html' ? 'is-html' : 'is-js')
  frame.setAttribute('sandbox', 'allow-scripts')
  frame.setAttribute('title', '代码运行结果')
  frame.setAttribute('referrerpolicy', 'no-referrer')
  const head = panel.querySelector('.code-run-head')
  if (head) {
    head.insertAdjacentElement('afterend', frame)
  } else {
    panel.prepend(frame)
  }

  const state: PanelState = { panel, output, status, timer: undefined }
  registry.set(runId, state)

  state.timer = window.setTimeout(() => {
    if (status.dataset.state === 'running') {
      status.dataset.state = 'timeout'
      status.textContent = '执行超时或无输出'
      appendLine(output, 'error', '执行超时或无输出（5 秒内无任何响应）')
    }
    registry.delete(runId)
  }, RUN_TIMEOUT)

  frame.srcdoc = lang === 'html' ? buildHtmlDoc(code, runId) : buildJsDoc(code, runId)
}

function createPanel(): HTMLElement {
  const panel = document.createElement('div')
  panel.className = 'code-run-panel'
  panel.innerHTML = [
    '<div class="code-run-head">',
    '<span class="code-run-label">运行输出</span>',
    '<span class="code-run-status" data-status></span>',
    '<span class="code-run-tools">',
    '<button type="button" class="code-run-rerun">重跑</button>',
    '<button type="button" class="code-run-close">收起</button>',
    '</span>',
    '</div>',
    '<div class="code-run-output" data-output></div>',
  ].join('')

  panel.querySelector('.code-run-rerun')?.addEventListener('click', () => {
    const code = panel.dataset.code ?? ''
    const lang = panel.dataset.lang ?? 'js'
    runPanel(panel, code, lang)
  })
  panel.querySelector('.code-run-close')?.addEventListener('click', () => {
    collapsePanel(panel)
  })
  return panel
}

/**
 * 处理 `.code-run` 按钮点击：创建 / 展开 / 收起运行面板并执行代码。
 * 再次点击已展开的面板会收起；点击「重跑」可重新执行。
 */
export function handleRunButton(button: HTMLButtonElement): void {
  const codeBlock = button.closest('.code-block') as HTMLElement | null
  if (!codeBlock) {
    return
  }
  attachListener()

  const code = decodeURIComponent(button.dataset.code || '')
  const lang = (button.dataset.lang || 'js').toLowerCase()

  const next = codeBlock.nextElementSibling as HTMLElement | null
  const existing = next && next.classList.contains('code-run-panel') ? next : null

  if (existing) {
    if (existing.classList.contains('is-open')) {
      collapsePanel(existing)
      return
    }
    existing.classList.add('is-open')
    button.textContent = '收起'
    button.classList.add('is-active')
    runPanel(existing, code, lang)
    return
  }

  const panel = createPanel()
  codeBlock.insertAdjacentElement('afterend', panel)
  panel.classList.add('is-open')
  button.textContent = '收起'
  button.classList.add('is-active')
  runPanel(panel, code, lang)
}

/** 正文重新渲染时清理旧的运行状态（保留 message 监听）。 */
export function clearCodeRuns(): void {
  for (const state of registry.values()) {
    clearTimer(state)
  }
  registry.clear()
}

/** 组件卸载时彻底清理：计时器、注册表与 message 监听。 */
export function disposeCodeRuns(): void {
  clearCodeRuns()
  if (listenerAttached) {
    window.removeEventListener('message', onWindowMessage)
    listenerAttached = false
  }
}
