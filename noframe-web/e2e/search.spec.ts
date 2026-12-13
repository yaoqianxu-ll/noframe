import { expect, test } from '@playwright/test'

test('搜索表单返回结果区域', async ({ page }) => {
  await page.goto('/search', { waitUntil: 'domcontentloaded' })
  await page.getByRole('textbox', { name: '搜索' }).fill('Vue')
  await page.getByRole('button', { name: '搜索' }).click()
  await expect(page.getByText(/搜索\s*“Vue”/)).toBeVisible({ timeout: 20_000 })
})
