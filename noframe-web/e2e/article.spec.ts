import { expect, test } from '@playwright/test'

test('种子文章详情可渲染', async ({ page }) => {
  await page.goto('/journal/breathing-homepage-vue-bits', { waitUntil: 'domcontentloaded' })
  await expect(
    page.getByText('用 Vue 3 与 VueBits 打造会呼吸的首页').first(),
  ).toBeVisible({ timeout: 20_000 })
})
