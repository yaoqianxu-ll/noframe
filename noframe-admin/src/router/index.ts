import { createRouter, createWebHistory } from 'vue-router'
import { useAdminAuthStore } from '@/stores/auth'
import { READONLY_HIDDEN_ROUTES } from '@/stores/adminMenu'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/',
      component: () => import('@/layouts/AdminLayout.vue'),
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', name: 'dashboard', component: () => import('@/views/dashboard/DashboardView.vue'), meta: { title: '仪表盘' } },
        { path: 'reviews/workbench', name: 'review-workbench', component: () => import('@/views/review/ReviewWorkbenchView.vue'), meta: { title: '审核工作台' } },
        { path: 'profile', name: 'profile', component: () => import('@/views/profile/ProfileView.vue'), meta: { title: '个人资料' } },
        { path: 'content/articles', name: 'articles', component: () => import('@/views/article/ArticleListView.vue'), meta: { title: '文章管理' } },
        { path: 'content/articles/edit/:id?', name: 'article-edit', component: () => import('@/views/article/ArticleEditView.vue'), meta: { title: '编辑文章' } },
        { path: 'content/reviews', name: 'article-reviews', component: () => import('@/views/article/ArticleReviewView.vue'), meta: { title: '文章审核' } },
        { path: 'content/categories', name: 'categories', component: () => import('@/views/category/CategoryListView.vue'), meta: { title: '分类管理' } },
        { path: 'content/tags', name: 'tags', component: () => import('@/views/tag/TagListView.vue'), meta: { title: '标签管理' } },
        { path: 'content/projects', name: 'projects', component: () => import('@/views/project/ProjectListView.vue'), meta: { title: '作品管理' } },
        { path: 'content/labs', name: 'labs', component: () => import('@/views/laboratory/LabListView.vue'), meta: { title: '实验室管理' } },
        { path: 'content/notes', name: 'notes', component: () => import('@/views/note/NoteListView.vue'), meta: { title: '笔记管理' } },
        { path: 'content/snippets', name: 'snippets', component: () => import('@/views/snippet/SnippetListView.vue'), meta: { title: '代码片段' } },
        { path: 'content/series', name: 'series', component: () => import('@/views/series/SeriesListView.vue'), meta: { title: '专栏管理' } },
        { path: 'content/albums', name: 'albums', component: () => import('@/views/gallery/AlbumListView.vue'), meta: { title: '相册管理' } },
        { path: 'operations/banners', name: 'banners', component: () => import('@/views/banner/BannerListView.vue'), meta: { title: 'Banner 管理' } },
        { path: 'operations/comments', name: 'comments', component: () => import('@/views/comment/CommentListView.vue'), meta: { title: '评论管理' } },
        { path: 'operations/guestbook', name: 'guestbook', component: () => import('@/views/guestbook/GuestbookView.vue'), meta: { title: '留言板' } },
        { path: 'operations/webmentions', name: 'webmentions', component: () => import('@/views/webmention/WebmentionListView.vue'), meta: { title: 'Webmention' } },
        { path: 'operations/questions', name: 'questions', component: () => import('@/views/question/QuestionListView.vue'), meta: { title: '提问箱' } },
        { path: 'operations/friend-links', name: 'friend-links', component: () => import('@/views/friendlink/FriendLinkView.vue'), meta: { title: '友链管理' } },
        { path: 'operations/notices', name: 'notices', component: () => import('@/views/notification/NoticeListView.vue'), meta: { title: '通知管理' } },
        { path: 'operations/newsletter', name: 'newsletter', component: () => import('@/views/notification/NewsletterView.vue'), meta: { title: 'Newsletter 订阅' } },
        { path: 'users', name: 'users', component: () => import('@/views/user/UserListView.vue'), meta: { title: '用户管理' } },
        { path: 'users/avatar-reviews', name: 'avatar-reviews', component: () => import('@/views/user/AvatarReviewView.vue'), meta: { title: '头像审核' } },
        { path: 'files', name: 'files', component: () => import('@/views/file/FileListView.vue'), meta: { title: '文件管理' } },
        { path: 'system/menus', name: 'nav-menus', component: () => import('@/views/system/NavMenuView.vue'), meta: { title: '前台导航' } },
        { path: 'system/admin-menus', name: 'admin-menus', component: () => import('@/views/system/AdminMenuView.vue'), meta: { title: '后台菜单' } },
        { path: 'system/site', name: 'site-config', component: () => import('@/views/system/SiteConfigView.vue'), meta: { title: '站点配置' } },
        { path: 'system/logs', name: 'logs', component: () => import('@/views/system/LogListView.vue'), meta: { title: '系统日志' } },
        { path: 'system/agents', name: 'agent-audits', component: () => import('@/views/agent/AgentAuditView.vue'), meta: { title: 'Agent 审计' } },
        { path: 'system/backup', name: 'backup', component: () => import('@/views/system/BackupView.vue'), meta: { title: '数据备份' } },
        { path: 'system/proxy', name: 'proxy', component: () => import('@/views/system/ProxyView.vue'), meta: { title: '代理节点' } },
        { path: 'system/digest', name: 'daily-digest', component: () => import('@/views/system/DailyDigestView.vue'), meta: { title: '站长日报' } },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('noframe_admin_token')
  if (!to.meta.public && !token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (token && !to.meta.public) {
    const auth = useAdminAuthStore()
    if (auth.isReadOnly && typeof to.name === 'string' && READONLY_HIDDEN_ROUTES.has(to.name)) {
      return { name: 'dashboard' }
    }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · NOFRAME 管理后台` : 'NOFRAME 管理后台'
})

export default router
