import { createRouter, createWebHistory } from 'vue-router'
import { recordVisit } from '@/api/site'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      component: () => import('@/components/layout/SiteShell.vue'),
      children: [
        { path: '', name: 'home', component: () => import('@/views/home/HomeView.vue') },
        { path: 'journal', name: 'journal', component: () => import('@/views/journal/JournalView.vue') },
        { path: 'journal/:slug', name: 'article', component: () => import('@/views/journal/ArticleDetailView.vue') },
        { path: 'works', name: 'works', component: () => import('@/views/works/WorksView.vue') },
        { path: 'works/:slug', name: 'work', component: () => import('@/views/works/WorkDetailView.vue') },
        { path: 'lab', name: 'lab', component: () => import('@/views/lab/LabView.vue') },
        { path: 'lab/:slug', name: 'lab-detail', component: () => import('@/views/lab/LabDetailView.vue') },
        { path: 'notes', name: 'notes', component: () => import('@/views/notes/NotesView.vue') },
        { path: 'notes/graph', name: 'note-graph', component: () => import('@/views/notes/NoteGraphView.vue') },
        { path: 'notes/:slug', name: 'note', component: () => import('@/views/notes/NoteDetailView.vue') },
        { path: 'about', name: 'about', component: () => import('@/views/about/AboutView.vue') },
        { path: 'guestbook', name: 'guestbook', component: () => import('@/views/guestbook/GuestbookView.vue') },
        { path: 'snippets', name: 'snippets', component: () => import('@/views/snippets/SnippetsView.vue') },
        { path: 'questions', name: 'questions', component: () => import('@/views/question/QuestionView.vue') },
        { path: 'series', name: 'series', component: () => import('@/views/series/SeriesListView.vue') },
        { path: 'series/:slug', name: 'series-detail', component: () => import('@/views/series/SeriesDetailView.vue') },
        { path: 'links', name: 'links', component: () => import('@/views/links/LinksView.vue') },
        { path: 'gallery', name: 'gallery', component: () => import('@/views/gallery/GalleryView.vue') },
        { path: 'gallery/:slug', name: 'gallery-album', component: () => import('@/views/gallery/GalleryAlbumView.vue') },
        { path: 'archive', name: 'archive', component: () => import('@/views/archive/ArchiveView.vue') },
        { path: 'stats/:year?', name: 'stats', component: () => import('@/views/stats/StatsView.vue') },
        { path: 'now', name: 'now', component: () => import('@/views/stats/NowView.vue') },
        { path: 'offline', name: 'offline', component: () => import('@/views/stats/OfflineView.vue') },
        { path: 'search', name: 'search', component: () => import('@/views/search/SearchView.vue') },
        { path: 'tools', name: 'tools', component: () => import('@/views/tools/ToolsView.vue') },
        { path: 'mcp', name: 'mcp', component: () => import('@/views/mcp/McpView.vue') },
        { path: 'inspiration', name: 'inspiration', component: () => import('@/views/inspiration/InspirationView.vue'), meta: { requiresAuth: true } },
        { path: 'me/posts', name: 'my-posts', component: () => import('@/views/user/MyPostsView.vue'), meta: { requiresAuth: true } },
        { path: 'friends', name: 'friends', component: () => import('@/views/user/FriendsView.vue'), meta: { requiresAuth: true } },
        { path: 'u/:id', name: 'user-profile', component: () => import('@/views/user/UserProfileView.vue') },
        { path: 'card/:id', name: 'user-card', component: () => import('@/views/user/UserCardView.vue') },
      ],
    },
    {
      path: '/ask',
      name: 'ask',
      component: () => import('@/pages/ai/AiView.vue'),
    },
    {
      path: '/studio',
      component: () => import('@/components/layout/WorkspaceShell.vue'),
      children: [
        { path: '', name: 'studio', component: () => import('@/views/studio/StudioView.vue'), meta: { requiresAuth: true } },
        { path: 'agents', name: 'studio-agent', component: () => import('@/views/studio/StudioAgentView.vue'), meta: { requiresAuth: true } },
        { path: 'edit/:id?', name: 'studio-edit', component: () => import('@/views/studio/StudioEditView.vue'), meta: { requiresAuth: true } },
        { path: 'transfer', name: 'studio-transfer', component: () => import('@/views/studio/ContentTransferView.vue'), meta: { requiresAuth: true } },
      ],
    },
    {
      path: '/chat',
      component: () => import('@/components/layout/WorkspaceShell.vue'),
      children: [
        { path: '', name: 'chat', component: () => import('@/views/chat/ChatView.vue'), meta: { requiresAuth: true } },
      ],
    },
    {
      path: '/notifications',
      component: () => import('@/components/layout/WorkspaceShell.vue'),
      children: [
        { path: '', name: 'notifications', component: () => import('@/views/notification/NotificationView.vue'), meta: { requiresAuth: true } },
      ],
    },
    { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/auth/RegisterView.vue') },
    { path: '/oauth/callback', name: 'oauth-callback', component: () => import('@/views/auth/OAuthCallbackView.vue') },
    { path: '/profile', name: 'profile', component: () => import('@/views/auth/ProfileView.vue') },
    {
      path: '/newsletter/unsubscribe',
      name: 'newsletter-unsubscribe',
      component: () => import('@/views/auth/NewsletterUnsubscribeView.vue'),
    },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/error/NotFoundView.vue') },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('noframe_token')
  if ((to.name === 'profile' || to.meta.requiresAuth) && !token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})

const visitPageTypes: Record<string, string> = {
  home: 'home',
  journal: 'article',
  article: 'article',
  works: 'works',
  work: 'works',
  lab: 'lab',
  'lab-detail': 'lab',
  notes: 'notes',
  'note-graph': 'notes',
  note: 'notes',
  about: 'about',
  guestbook: 'other',
  snippets: 'other',
  questions: 'other',
  series: 'other',
  'series-detail': 'other',
  links: 'other',
  gallery: 'other',
  'gallery-album': 'other',
  archive: 'other',
  stats: 'other',
  now: 'about',
  offline: 'about',
  search: 'search',
  tools: 'other',
  inspiration: 'other',
  mcp: 'other',
  ask: 'other',
}

router.afterEach((to) => {
  const pageType = visitPageTypes[String(to.name)]
  if (pageType) {
    recordVisit({ path: to.fullPath.slice(0, 255), pageType }).catch(() => undefined)
  }
  const base = 'NOFRAME'
  const titles: Record<string, string> = {
    home: '个人数字实验室',
    journal: 'Journal · 文章',
    works: 'Works · 作品',
    lab: 'Lab · 实验室',
    notes: 'Notes · 笔记',
    'note-graph': 'Notes · 知识图谱',
    about: 'About · 关于',
    guestbook: 'Guestbook · 留言板',
    snippets: 'Snippets · 代码片段',
    questions: 'Questions · 提问箱',
    series: 'Series · 专栏',
    'series-detail': 'Series · 专栏',
    links: 'Links · 友链',
    gallery: 'Gallery · 相册',
    'gallery-album': 'Gallery · 相册',
    archive: 'Archive · 归档',
    stats: 'Stats · 数据面板',
    now: 'Now · 现在',
    offline: 'Offline · 离线阅读',
    search: 'Search · 搜索',
    tools: 'Tools · 小工具',
    mcp: 'MCP · AI 接入',
    inspiration: 'Inspiration · 灵感箱',
    ask: 'Ask · 站内 AI 问答',
    studio: 'Studio · 创作中心',
    'studio-agent': 'Studio · Agent 工作台',
    'studio-edit': 'Studio · 写文章',
    'studio-transfer': 'Studio · 内容迁移',
    chat: 'Chat · 消息',
    notifications: '通知中心',
    login: '登录',
    register: '注册',
    profile: '个人中心',
    'my-posts': '我的发布',
    friends: '我的好友',
    'user-profile': '个人主页',
    'user-card': '个人名片',
    'newsletter-unsubscribe': '退订周报',
    'oauth-callback': '第三方登录',
  }
  const label = titles[String(to.name)] ?? ''
  document.title = label ? `${label} · ${base}` : base
})

export default router
