export interface HomeConfig {
  eyebrow: string
  title: string
  titleAccent: string
  description: string
  focusWords: string[]
  primaryLabel: string
  primaryLink: string
  secondaryLabel: string
  secondaryLink: string
  sceneEnabled: boolean
  sceneMaxObjects: number
  sceneParticles: number
  sceneHint: string
  journalTitle: string
  journalDescription: string
  worksTitle: string
  worksDescription: string
  labsTitle: string
  labsDescription: string
  notesTitle: string
  notesDescription: string
  ctaEyebrow: string
  ctaTitle: string
  ctaAccent: string
  ctaDescription: string
}

export const DEFAULT_HOME_CONFIG: HomeConfig = {
  eyebrow: 'NOFRAME / PERSONAL DIGITAL LAB',
  title: '打破',
  titleAccent: '框架',
  description: '在代码、设计与实验之间，构建一个不设边界的数字世界。',
  focusWords: ['写代码', '做设计', '跑实验', '记笔记'],
  primaryLabel: '进入 Journal',
  primaryLink: '/journal',
  secondaryLabel: '浏览作品',
  secondaryLink: '/works',
  sceneEnabled: true,
  sceneMaxObjects: 6,
  sceneParticles: 420,
  sceneHint: '移动视角 · 点击物件进入',
  journalTitle: '最新写作',
  journalDescription: '构建过程、工程实践与日常思考的长期记录。',
  worksTitle: '精选作品',
  worksDescription: '从想法到上线，会被长期维护的产品与实验。',
  labsTitle: '实验室',
  labsDescription: '在浏览器里跑的交互实验，欢迎上手玩一玩。',
  notesTitle: '最近笔记',
  notesDescription: '短小的学习切片，记下刚弄明白的事。',
  ctaEyebrow: 'OPEN FOR COLLABORATION',
  ctaTitle: '有一个想法？',
  ctaAccent: '一起把它做出来。',
  ctaDescription: '产品、交互实验或一篇长文，都欢迎来信聊聊。',
}

function cleanText(value: string | undefined, fallback: string, maxLength: number) {
  const text = value?.trim()
  return text ? text.slice(0, maxLength) : fallback
}

function cleanBoolean(value: string | undefined, fallback: boolean) {
  if (value === 'true' || value === '1') return true
  if (value === 'false' || value === '0') return false
  return fallback
}

function cleanInteger(value: string | undefined, fallback: number, min: number, max: number) {
  const parsed = Number.parseInt(value ?? '', 10)
  if (!Number.isFinite(parsed)) return fallback
  return Math.min(max, Math.max(min, parsed))
}

function cleanWords(value: string | undefined, fallback: string[]) {
  const words = (value ?? '')
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
    .slice(0, 6)
    .map((item) => item.slice(0, 20))
  return words.length ? words : fallback
}

/**
 * 只允许站内绝对路径、HTTP(S) 与 mailto，避免后台误填 javascript: 等协议。
 */
export function safeHomeLink(value: string | undefined, fallback: string) {
  const link = value?.trim() ?? ''
  if (link.startsWith('/') && !link.startsWith('//')) return link
  if (/^https?:\/\/[^\s]+$/i.test(link) || /^mailto:[^\s]+$/i.test(link)) return link
  return fallback
}

export function isExternalHomeLink(link: string) {
  return /^https?:\/\//i.test(link) || /^mailto:/i.test(link)
}

export function resolveHomeConfig(config?: Record<string, string>): HomeConfig {
  const values = config ?? {}
  const defaults = DEFAULT_HOME_CONFIG
  return {
    eyebrow: cleanText(values.homepage_eyebrow, defaults.eyebrow, 80),
    title: cleanText(values.homepage_title, defaults.title, 24),
    titleAccent: cleanText(values.homepage_title_accent, defaults.titleAccent, 24),
    description: cleanText(values.homepage_description, defaults.description, 260),
    focusWords: cleanWords(values.homepage_focus_words, defaults.focusWords),
    primaryLabel: cleanText(values.homepage_primary_label, defaults.primaryLabel, 40),
    primaryLink: safeHomeLink(values.homepage_primary_link, defaults.primaryLink),
    secondaryLabel: cleanText(values.homepage_secondary_label, defaults.secondaryLabel, 40),
    secondaryLink: safeHomeLink(values.homepage_secondary_link, defaults.secondaryLink),
    sceneEnabled: cleanBoolean(values.homepage_scene_enabled, defaults.sceneEnabled),
    sceneMaxObjects: cleanInteger(values.homepage_scene_max_objects, defaults.sceneMaxObjects, 3, 12),
    sceneParticles: cleanInteger(values.homepage_scene_particles, defaults.sceneParticles, 80, 900),
    sceneHint: cleanText(values.homepage_scene_hint, defaults.sceneHint, 60),
    journalTitle: cleanText(values.homepage_journal_title, defaults.journalTitle, 32),
    journalDescription: cleanText(
      values.homepage_journal_description,
      defaults.journalDescription,
      160,
    ),
    worksTitle: cleanText(values.homepage_works_title, defaults.worksTitle, 32),
    worksDescription: cleanText(
      values.homepage_works_description,
      defaults.worksDescription,
      160,
    ),
    labsTitle: cleanText(values.homepage_labs_title, defaults.labsTitle, 32),
    labsDescription: cleanText(values.homepage_labs_description, defaults.labsDescription, 160),
    notesTitle: cleanText(values.homepage_notes_title, defaults.notesTitle, 32),
    notesDescription: cleanText(values.homepage_notes_description, defaults.notesDescription, 160),
    ctaEyebrow: cleanText(values.homepage_cta_eyebrow, defaults.ctaEyebrow, 80),
    ctaTitle: cleanText(values.homepage_cta_title, defaults.ctaTitle, 60),
    ctaAccent: cleanText(values.homepage_cta_accent, defaults.ctaAccent, 60),
    ctaDescription: cleanText(values.homepage_cta_description, defaults.ctaDescription, 180),
  }
}
