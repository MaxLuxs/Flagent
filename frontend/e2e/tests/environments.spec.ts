import { test, expect } from '@playwright/test';

test.describe('Environments @oss', () => {
  test('lists environments and creates one', async ({ page }) => {
    await page.goto('/environments');
    await page.waitForLoadState('domcontentloaded');
    await expect(
      page.getByRole('heading', { name: /Environments|Окружения|环境/i }).first()
    ).toBeVisible({ timeout: 15000 });
    await expect(page.getByText('default', { exact: true }).first()).toBeVisible({ timeout: 10000 });

    const suffix = Date.now().toString();
    await page.getByRole('button', { name: /New environment|Новое окружение|新建环境/i }).click();
    await page.locator('input').nth(0).fill(`Stage ${suffix}`);
    await page.locator('input').nth(1).fill(`stage_${suffix}`);
    await page.getByRole('button', { name: /New environment|Новое окружение|新建环境/i }).last().click();
    await expect(page.getByText(`stage_${suffix}`).first()).toBeVisible({ timeout: 10000 });
    await expect(page.locator('select').filter({ hasText: /All environments|Все окружения|全部环境/ }).first()).toBeVisible();
  });
});
