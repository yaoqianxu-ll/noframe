import { expect, test } from '@playwright/test'

test('后端健康检查与指标端点可用', async ({ request }) => {
  const health = await request.get('http://127.0.0.1:8081/actuator/health')
  expect(health.ok()).toBeTruthy()
  expect((await health.json()).status).toBe('UP')

  const metrics = await request.get('http://127.0.0.1:8081/actuator/prometheus')
  expect(metrics.ok()).toBeTruthy()
  expect(await metrics.text()).toContain('noframe_chat_online_users')
})
