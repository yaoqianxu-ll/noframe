export interface NavIconOption {
  value: string
  label: string
  carbon: string
}

/**
 * 前台导航可选图标。value 必须与 noframe-web/src/components/layout/NavIcon.vue 的键保持一致。
 */
export const NAV_ICONS: NavIconOption[] = [
  { value: 'book-open', label: '书本 / 博客', carbon: 'carbon:book' },
  { value: 'briefcase', label: '作品集', carbon: 'carbon:portfolio' },
  { value: 'flask', label: '实验室', carbon: 'carbon:chemistry' },
  { value: 'notebook', label: '笔记', carbon: 'carbon:notebook' },
  { value: 'sparkles', label: '创作 / 灵感', carbon: 'carbon:pen' },
  { value: 'user', label: '关于 / 个人', carbon: 'carbon:user' },
  { value: 'home', label: '首页', carbon: 'carbon:home' },
  { value: 'search', label: '搜索', carbon: 'carbon:search' },
  { value: 'message', label: '消息 / 交流', carbon: 'carbon:chat' },
  { value: 'code', label: '代码', carbon: 'carbon:code' },
  { value: 'palette', label: '设计 / 色彩', carbon: 'carbon:color-palette' },
  { value: 'file-text', label: '文章 / 文档', carbon: 'carbon:document' },
  { value: 'image', label: '图片', carbon: 'carbon:image' },
  { value: 'link', label: '链接', carbon: 'carbon:link' },
  { value: 'star', label: '收藏', carbon: 'carbon:star' },
  { value: 'rss', label: 'RSS 订阅', carbon: 'carbon:rss' },
  { value: 'mail', label: '邮箱', carbon: 'carbon:email' },
  { value: 'tag', label: '标签', carbon: 'carbon:tag' },
  { value: 'folder', label: '归档 / 目录', carbon: 'carbon:folder' },
  { value: 'compass', label: '探索', carbon: 'carbon:explore' },
  { value: 'zap', label: '动态', carbon: 'carbon:flash' },
  { value: 'globe', label: '站点 / 外链', carbon: 'carbon:earth' },
  { value: 'graduation', label: '教程 / 学习', carbon: 'carbon:education' },
  { value: 'layers', label: '集合', carbon: 'carbon:layers' },
  { value: 'camera', label: '摄影', carbon: 'carbon:camera' },
  { value: 'music', label: '音乐', carbon: 'carbon:music' },
  { value: 'play', label: '视频 / 播客', carbon: 'carbon:play' },
]
