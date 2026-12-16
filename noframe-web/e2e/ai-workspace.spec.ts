import { expect, test } from '@playwright/test'

test('AI 数字分身工作台可管理长期记忆', async ({ page }) => {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByPlaceholder(/you@example.com 或 username/).fill('demo')
  await page.getByPlaceholder('输入密码').fill('Demo@123456')
  await page.locator('button[type="submit"]').click()
  await expect.poll(
    () => page.evaluate(() => localStorage.getItem('noframe_token')),
    { timeout: 20_000 },
  ).toBeTruthy()

  await page.goto('/ask', { waitUntil: 'domcontentloaded' })
  await expect(page.locator('.ai-desktop-page .digital-human')).toBeVisible({ timeout: 20_000 })
  await expect(page.locator('.workspace-presence')).toContainText('在线待机')

  await page.getByRole('button', { name: '记忆', exact: true }).click()
  const dialog = page.getByRole('dialog', { name: '长期记忆管理' })
  await expect(dialog).toBeVisible()

  const content = `E2E 记忆 ${Date.now()}：回答先给结论，再补充依据`
  await dialog.getByPlaceholder('例如：回答时先给结论，再补充不超过三点的依据').fill(content)
  await dialog.getByRole('button', { name: '添加记忆' }).click()

  const item = dialog.locator('.memory-item').filter({ hasText: content })
  await expect(item).toBeVisible({ timeout: 10_000 })

  page.once('dialog', (confirm) => confirm.accept())
  await item.getByRole('button', { name: '删除' }).click()
  await expect(item).toHaveCount(0, { timeout: 10_000 })
})
