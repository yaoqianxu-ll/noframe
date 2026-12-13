import { expect, test, type Page } from '@playwright/test'
import { generateTotp } from './totp'

async function loginAdmin(page: Page) {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByPlaceholder('admin').fill(process.env.E2E_ADMIN_USERNAME || 'admin')
  await page.getByPlaceholder('请输入密码').fill(process.env.E2E_ADMIN_PASSWORD || 'admin123')
  await page.getByRole('button', { name: '进入控制台' }).click()

  const twoFactorInput = page.getByPlaceholder('000000 或恢复码')
  await Promise.race([
    page.waitForURL(/\/dashboard/, { timeout: 10_000 }).catch(() => undefined),
    twoFactorInput.waitFor({ state: 'visible', timeout: 10_000 }).catch(() => undefined),
  ])
  if (await twoFactorInput.isVisible()) {
    const secret = process.env.E2E_ADMIN_TOTP_SECRET
    if (!secret) {
      throw new Error('管理员已开启两步验证，请设置 E2E_ADMIN_TOTP_SECRET 后重试')
    }
    await twoFactorInput.fill(generateTotp(secret))
    await page.getByRole('button', { name: '验证并登录' }).click()
  }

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

test('个人资料展示邮箱与两步验证入口', async ({ page }) => {
  await loginAdmin(page)
  await page.goto('/profile')
  await expect(page.getByText('绑定邮箱').first()).toBeVisible({ timeout: 20_000 })
  await expect(page.getByText('两步验证').first()).toBeVisible({ timeout: 20_000 })
})
