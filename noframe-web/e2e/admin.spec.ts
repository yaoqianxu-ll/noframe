import { expect, test } from '@playwright/test'

test('管理员可登录后台', async ({ page }) => {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByPlaceholder('admin').fill('admin')
  await page.getByPlaceholder('请输入密码').fill('admin123')
  await page.getByRole('button', { name: '进入控制台' }).click()
  await expect(page).toHaveURL(/\/dashboard/, { timeout: 20_000 })
  await expect.poll(
    () => page.evaluate(() => localStorage.getItem('noframe_admin_token')),
    { timeout: 20_000 },
  ).toBeTruthy()
})
