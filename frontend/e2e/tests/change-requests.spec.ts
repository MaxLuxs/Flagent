import { test, expect } from '@playwright/test';

test.describe('Change requests @oss', () => {
  test('lists the queue and shows create controls', async ({ page }) => {
    await page.goto('/change-requests');
    await page.waitForLoadState('domcontentloaded');
    await expect(
      page.getByRole('heading', { name: /Change requests|Заявки|变更请求/i }).first()
    ).toBeVisible({ timeout: 15000 });
    await expect(
      page.getByRole('button', { name: /Create request|Создать заявку|创建请求/i })
    ).toBeVisible({ timeout: 10000 });
  });
});
