import { expect, test } from '@playwright/test'

test('首页可访问并渲染品牌', async ({ page }) => {
  await page.goto('/', { waitUntil: 'domcontentloaded' })
  await expect(page).toHaveTitle(/NOFRAME/)
  await expect(page.locator('body')).toContainText('NOFRAME')
})
