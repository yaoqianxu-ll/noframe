export interface AdminMenuIconOption {
  value: string
  label: string
}

/**
 * 后台侧边栏常用图标（Iconify carbon），支持在选择器中直接输入自定义图标名。
 */
export const ADMIN_MENU_ICONS: AdminMenuIconOption[] = [
  { value: 'carbon:dashboard', label: '仪表盘' },
  { value: 'carbon:document', label: '文档' },
  { value: 'carbon:blog', label: '博客' },
  { value: 'carbon:document-check', label: '审核' },
  { value: 'carbon:category', label: '分类' },
  { value: 'carbon:tag', label: '标签' },
  { value: 'carbon:portfolio', label: '作品集' },
  { value: 'carbon:chemistry', label: '实验室' },
  { value: 'carbon:notebook', label: '笔记' },
  { value: 'carbon:bullhorn', label: '运营 / 公告' },
  { value: 'carbon:image', label: '图片' },
  { value: 'carbon:chat', label: '评论 / 消息' },
  { value: 'carbon:notification', label: '通知' },
  { value: 'carbon:user', label: '用户' },
  { value: 'carbon:user-multiple', label: '用户组' },
  { value: 'carbon:user-avatar', label: '头像' },
  { value: 'carbon:folder', label: '文件夹' },
  { value: 'carbon:settings', label: '设置' },
  { value: 'carbon:menu', label: '菜单' },
  { value: 'carbon:grid', label: '网格 / 后台菜单' },
  { value: 'carbon:settings-adjust', label: '参数设置' },
  { value: 'carbon:list', label: '列表' },
  { value: 'carbon:data-table', label: '数据表' },
  { value: 'carbon:chart-line', label: '图表' },
  { value: 'carbon:flag', label: '标记' },
  { value: 'carbon:star', label: '星标' },
  { value: 'carbon:tools', label: '工具' },
  { value: 'carbon:group', label: '分组' },
  { value: 'carbon:locked', label: '权限' },
]
