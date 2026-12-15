import { request } from './http'

export interface ProxyNodeVO {
  name: string
  type: string
  delay: number
  alive: boolean
  autoBest?: boolean
}

export interface ProxyStatusVO {
  controllerUrl: string
  testUrl: string
  current: string
  autoNode: string
  autoDelay: number
  nodes: ProxyNodeVO[]
}

export interface ProxyConnectionVO {
  host: string
  destinationIP: string
  destinationPort: number
  network: string
  type: string
  rule: string
  chains: string
  upload: number
  download: number
}

export interface ProxyTrafficVO {
  downloadTotal: number
  uploadTotal: number
  downloadRate: number
  uploadRate: number
  activeConnections: number
  connections: ProxyConnectionVO[]
}

export function getProxyStatus() {
  return request<ProxyStatusVO>({ url: '/admin/proxy/status' })
}

export function selectProxyNode(name: string) {
  return request<void>({ url: '/admin/proxy/select', method: 'PUT', data: { name } })
}

export function testProxyNodes() {
  return request<Record<string, number>>({ url: '/admin/proxy/test', method: 'POST', timeout: 30000 })
}

export function getProxyTraffic() {
  return request<ProxyTrafficVO>({ url: '/admin/proxy/traffic' })
}
