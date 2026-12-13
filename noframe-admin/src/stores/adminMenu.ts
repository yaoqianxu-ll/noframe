import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getAdminMenuTree, type AdminMenuVO } from '@/api/adminMenus'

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
    label: '内容管理',
    routeName: null,
    icon: 'carbon:document',
    sort: 2,
    status: 1,
    children: [
      { id: -21, parentId: -2, label: '文章管理', routeName: 'articles', icon: 'carbon:blog', sort: 1, status: 1, children: [] },
      { id: -22, parentId: -2, label: '文章审核', routeName: 'article-reviews', icon: 'carbon:document-check', sort: 2, status: 1, children: [] },
      { id: -23, parentId: -2, label: '分类管理', routeName: 'categories', icon: 'carbon:category', sort: 3, status: 1, children: [] },
      { id: -24, parentId: -2, label: '标签管理', routeName: 'tags', icon: 'carbon:tag', sort: 4, status: 1, children: [] },
      { id: -25, parentId: -2, label: '作品管理', routeName: 'projects', icon: 'carbon:portfolio', sort: 5, status: 1, children: [] },
      { id: -26, parentId: -2, label: '实验室管理', routeName: 'labs', icon: 'carbon:chemistry', sort: 6, status: 1, children: [] },
      { id: -27, parentId: -2, label: '笔记管理', routeName: 'notes', icon: 'carbon:notebook', sort: 7, status: 1, children: [] },
    ],
  },
  {
    id: -3,
    parentId: null,
    label: '运营管理',
    routeName: null,
    icon: 'carbon:bullhorn',
    sort: 3,
    status: 1,
    children: [
      { id: -31, parentId: -3, label: 'Banner 管理', routeName: 'banners', icon: 'carbon:image', sort: 1, status: 1, children: [] },
      { id: -32, parentId: -3, label: '评论管理', routeName: 'comments', icon: 'carbon:chat', sort: 2, status: 1, children: [] },
      { id: -33, parentId: -3, label: '通知管理', routeName: 'notices', icon: 'carbon:notification', sort: 3, status: 1, children: [] },
    ],
  },
  { id: -4, parentId: null, label: '用户管理', routeName: 'users', icon: 'carbon:user-multiple', sort: 4, status: 1, children: [] },
  { id: -5, parentId: null, label: '头像审核', routeName: 'avatar-reviews', icon: 'carbon:user-avatar', sort: 5, status: 1, children: [] },
  { id: -6, parentId: null, label: '文件管理', routeName: 'files', icon: 'carbon:folder', sort: 6, status: 1, children: [] },
  {
    id: -7,
    parentId: null,
    label: '系统设置',
    routeName: null,
    icon: 'carbon:settings',
    sort: 7,
    status: 1,
    children: [
      { id: -71, parentId: -7, label: '前台导航', routeName: 'nav-menus', icon: 'carbon:menu', sort: 1, status: 1, children: [] },
      { id: -72, parentId: -7, label: '后台菜单', routeName: 'admin-menus', icon: 'carbon:grid', sort: 2, status: 1, children: [] },
      { id: -73, parentId: -7, label: '站点配置', routeName: 'site-config', icon: 'carbon:settings-adjust', sort: 3, status: 1, children: [] },
      { id: -74, parentId: -7, label: '系统日志', routeName: 'logs', icon: 'carbon:list', sort: 4, status: 1, children: [] },
      { id: -75, parentId: -7, label: '数据备份', routeName: 'backup', icon: 'carbon:data-base', sort: 5, status: 1, children: [] },
    ],
  },
]

export const useAdminMenuStore = defineStore('admin-menu', () => {
  const tree = ref<AdminMenuVO[]>([])
  const loaded = ref(false)
  const loading = ref(false)

  const menuTree = computed(() => (tree.value.length ? tree.value : FALLBACK))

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
