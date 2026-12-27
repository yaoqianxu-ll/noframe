import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getAdminMenuTree, type AdminMenuVO } from '@/api/adminMenus'
import { useAdminAuthStore } from './auth'

/**
 * 侧边栏兜底菜单：接口异常时仍可访问常用页面。
 * 未在当前版本注册的路由会由 AdminLayout 过滤掉。
 */
const FALLBACK: AdminMenuVO[] = [
  {
    id: -1,
    parentId: null,
    label: '仪表盘',
    routeName: 'dashboard',
    icon: 'carbon:dashboard',
    sort: 1,
    status: 1,
    children: [],
  },
  {
    id: -2,
    parentId: null,
    label: '内容',
    routeName: null,
    icon: 'carbon:document',
    sort: 2,
    status: 1,
    children: [
      { id: -21, parentId: -2, label: '文章管理', routeName: 'articles', icon: 'carbon:blog', sort: 1, status: 1, children: [] },
      { id: -22, parentId: -2, label: '专栏管理', routeName: 'series', icon: 'carbon:catalog', sort: 2, status: 1, children: [] },
      { id: -23, parentId: -2, label: '相册管理', routeName: 'albums', icon: 'carbon:image', sort: 3, status: 1, children: [] },
    ],
  },
  {
    id: -3,
    parentId: null,
    label: '资源',
    routeName: null,
    icon: 'carbon:folder',
    sort: 3,
    status: 1,
    children: [
      { id: -31, parentId: -3, label: '分类管理', routeName: 'categories', icon: 'carbon:category', sort: 1, status: 1, children: [] },
      { id: -32, parentId: -3, label: '标签管理', routeName: 'tags', icon: 'carbon:tag', sort: 2, status: 1, children: [] },
      { id: -33, parentId: -3, label: '作品管理', routeName: 'projects', icon: 'carbon:portfolio', sort: 3, status: 1, children: [] },
      { id: -34, parentId: -3, label: '实验室管理', routeName: 'labs', icon: 'carbon:chemistry', sort: 4, status: 1, children: [] },
      { id: -35, parentId: -3, label: '笔记管理', routeName: 'notes', icon: 'carbon:notebook', sort: 5, status: 1, children: [] },
    ],
  },
  {
    id: -4,
    parentId: null,
    label: '审核中心',
    routeName: null,
    icon: 'carbon:document-tasks',
    sort: 4,
    status: 1,
    children: [
      { id: -41, parentId: -4, label: '审核工作台', routeName: 'review-workbench', icon: 'carbon:review', sort: 1, status: 1, children: [] },
      { id: -42, parentId: -4, label: '文章审核', routeName: 'article-reviews', icon: 'carbon:document-tasks', sort: 2, status: 1, children: [] },
      { id: -43, parentId: -4, label: '头像审核', routeName: 'avatar-reviews', icon: 'carbon:user-avatar', sort: 3, status: 1, children: [] },
      { id: -44, parentId: -4, label: '评论管理', routeName: 'comments', icon: 'carbon:chat', sort: 4, status: 1, children: [] },
      { id: -45, parentId: -4, label: '留言板', routeName: 'guestbook', icon: 'carbon:forum', sort: 5, status: 1, children: [] },
      { id: -46, parentId: -4, label: '友链管理', routeName: 'friend-links', icon: 'carbon:link', sort: 6, status: 1, children: [] },
    ],
  },
  {
    id: -5,
    parentId: null,
    label: '运营管理',
    routeName: null,
    icon: 'carbon:bullhorn',
    sort: 5,
    status: 1,
    children: [
      { id: -51, parentId: -5, label: 'Banner 管理', routeName: 'banners', icon: 'carbon:image', sort: 1, status: 1, children: [] },
      { id: -52, parentId: -5, label: '通知管理', routeName: 'notices', icon: 'carbon:notification', sort: 2, status: 1, children: [] },
      { id: -53, parentId: -5, label: 'Newsletter 订阅', routeName: 'newsletter', icon: 'carbon:email', sort: 3, status: 1, children: [] },
    ],
  },
  { id: -6, parentId: null, label: '用户管理', routeName: 'users', icon: 'carbon:user-multiple', sort: 6, status: 1, children: [] },
  { id: -7, parentId: null, label: '文件管理', routeName: 'files', icon: 'carbon:folder', sort: 7, status: 1, children: [] },
  {
    id: -8,
    parentId: null,
    label: '系统设置',
    routeName: null,
    icon: 'carbon:settings',
    sort: 8,
    status: 1,
    children: [
      { id: -81, parentId: -8, label: '前台导航', routeName: 'nav-menus', icon: 'carbon:menu', sort: 1, status: 1, children: [] },
      { id: -82, parentId: -8, label: '后台菜单', routeName: 'admin-menus', icon: 'carbon:grid', sort: 2, status: 1, children: [] },
      { id: -83, parentId: -8, label: '站点配置', routeName: 'site-config', icon: 'carbon:settings-adjust', sort: 3, status: 1, children: [] },
      { id: -84, parentId: -8, label: '系统日志', routeName: 'logs', icon: 'carbon:list', sort: 4, status: 1, children: [] },
      { id: -85, parentId: -8, label: '数据备份', routeName: 'backup', icon: 'carbon:data-base', sort: 5, status: 1, children: [] },
      { id: -86, parentId: -8, label: '代理节点', routeName: 'proxy', icon: 'carbon:network-4', sort: 6, status: 1, children: [] },
      { id: -87, parentId: -8, label: '站长日报', routeName: 'daily-digest', icon: 'carbon:report', sort: 7, status: 1, children: [] },
    ],
  },
]

/** 只读账号不可访问的后台路由（与后端 ReadOnlyGuardInterceptor 白名单配套）。 */
export const READONLY_HIDDEN_ROUTES = new Set([
  'users',
  'nav-menus',
  'admin-menus',
  'site-config',
  'logs',
  'backup',
  'proxy',
  'agent-audits',
])

function filterForReadOnly(nodes: AdminMenuVO[]): AdminMenuVO[] {
  const result: AdminMenuVO[] = []
  for (const node of nodes) {
    if (node.routeName && READONLY_HIDDEN_ROUTES.has(node.routeName)) continue
    const children = node.children ? filterForReadOnly(node.children) : []
    if (node.routeName || children.length) {
      result.push({ ...node, children })
    }
  }
  return result
}

export const useAdminMenuStore = defineStore('admin-menu', () => {
  const auth = useAdminAuthStore()
  const tree = ref<AdminMenuVO[]>([])
  const loaded = ref(false)
  const loading = ref(false)

  const menuTree = computed(() => {
    const base = tree.value.length ? tree.value : FALLBACK
    return auth.isReadOnly ? filterForReadOnly(base) : base
  })

  async function load(force = false) {
    if (loaded.value && !force) return
    loading.value = true
    try {
      tree.value = await getAdminMenuTree()
      loaded.value = true
    } catch {
      tree.value = []
    } finally {
      loading.value = false
    }
  }

  return { tree, menuTree, loaded, loading, load }
})
