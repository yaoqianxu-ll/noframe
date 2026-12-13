import { expect, test } from '@playwright/test'

test('演示账号可登录', async ({ page }) => {
  await page.goto('/login', { waitUntil: 'domcontentloaded' })
  await page.getByPlaceholder(/you@example.com 或 username/).fill('demo')
  await page.getByPlaceholder('输入密码').fill('Demo@123456')
  await page.locator('button[type="submit"]').click()
  await expect.poll(
    () => page.evaluate(() => localStorage.getItem('noframe_token')),
    { timeout: 20_000 },
  ).toBeTruthy()
  await expect(page).not.toHaveURL(/\/login/)
})
