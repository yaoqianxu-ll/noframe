import { expect, test } from '@playwright/test'

test('首页可访问并渲染品牌', async ({ page }) => {
  await page.goto('/', { waitUntil: 'domcontentloaded' })
  await expect(page).toHaveTitle(/NOFRAME/)
  await expect(page.locator('body')).toContainText('NOFRAME')
})

test('减少动态效果时首页使用静态内容星图', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/', { waitUntil: 'domcontentloaded' })
  await expect(page.locator('.spatial-fallback')).toBeVisible()
  await expect(page.locator('.spatial-scene')).toHaveCount(0)
})
