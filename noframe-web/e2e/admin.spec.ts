import { expect, test, type Page } from '@playwright/test'

async function loginAdmin(page: Page) {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByPlaceholder('admin').fill('admin')
  await page.getByPlaceholder('请输入密码').fill('admin123')
  await page.getByRole('button', { name: '进入控制台' }).click()
  await expect(page).toHaveURL(/\/dashboard/, { timeout: 20_000 })
  await expect.poll(
    () => page.evaluate(() => localStorage.getItem('noframe_admin_token')),
    { timeout: 20_000 },
  ).toBeTruthy()
}

test('管理员可登录后台', async ({ page }) => {
  await loginAdmin(page)
})

test('后台备份面板展示还原演练', async ({ page }) => {
  await loginAdmin(page)
  await page.goto('/system/backup')
  await expect(page.getByText('还原演练').first()).toBeVisible({ timeout: 20_000 })
})

test('个人资料展示两步验证入口', async ({ page }) => {
  await loginAdmin(page)
  await page.goto('/profile')
  await expect(page.getByText('两步验证').first()).toBeVisible({ timeout: 20_000 })
})
