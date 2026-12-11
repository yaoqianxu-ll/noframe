import { request } from './http'

export interface AdminMenuVO {
  id: number
  parentId: number | null
  label: string
  routeName: string | null
  icon: string
  sort: number
  status: number
  children: AdminMenuVO[]
}

export interface AdminMenuPayload {
  parentId: number | null
  label: string
  routeName: string | null
  icon?: string
  sort?: number
  status?: number
}

export function listAdminMenus() {
  return request<AdminMenuVO[]>({ url: '/admin/admin-menus' })
}

export function getAdminMenuTree() {
  return request<AdminMenuVO[]>({ url: '/admin/admin-menus/tree' })
}

export function createAdminMenu(data: AdminMenuPayload) {
  return request<AdminMenuVO>({ url: '/admin/admin-menus', method: 'POST', data })
}

export function updateAdminMenu(id: number, data: AdminMenuPayload) {
  return request<AdminMenuVO>({ url: `/admin/admin-menus/${id}`, method: 'PUT', data })
}

export function deleteAdminMenu(id: number) {
  return request<void>({ url: `/admin/admin-menus/${id}`, method: 'DELETE' })
}

export function updateAdminMenuStatus(id: number, status: number) {
  return request<void>({ url: `/admin/admin-menus/${id}/status`, method: 'PATCH', data: { status } })
}

export function sortAdminMenus(ids: number[]) {
  return request<void>({ url: '/admin/admin-menus/sort', method: 'PUT', data: { ids } })
}
