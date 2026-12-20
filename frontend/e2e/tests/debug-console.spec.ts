import { test, expect } from '@playwright/test';
import { login } from '../helpers/api';

const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:18000';

test.describe('Debug Console @oss', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/debug');
  });

  test('displays Debug Console heading @smoke', async ({ page }) => {
    await page.waitForLoadState('domcontentloaded');
    await expect(
      page.locator('h2:has-text("Debug Console"), h2:has-text("Консоль отладки")')
    ).toBeVisible({ timeout: 15000 });
  });

  test('has Single and Batch evaluation tabs', async ({ page }) => {
    await page.waitForLoadState('domcontentloaded');
    await expect(
      page.getByRole('button', { name: /Оценка|Evaluation/i }).first()
    ).toBeVisible({ timeout: 10000 });
    await expect(
      page.getByRole('button', { name: /Пакетная оценка|Batch Evaluation/i }).first()
    ).toBeVisible({ timeout: 5000 });
  });

  test('can evaluate a flag', async ({ page, request }) => {
    await page.waitForLoadState('domcontentloaded');

    const auth = await login(request);
    expect(auth?.token).toBeTruthy();
    const headers = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${auth!.token}`,
    };
    const key = `e2e_debug_${Date.now()}`;
    const created = await request.post(`${BACKEND_URL}/api/v1/flags`, {
      headers,
      data: { description: 'E2E debug evaluation flag', key, template: 'simple_boolean_flag' },
    });
    expect(created.status()).toBe(200);
    const flag = (await created.json()) as { id: number; key?: string };
    const enabled = await request.put(`${BACKEND_URL}/api/v1/flags/${flag.id}/enabled`, {
      headers,
      data: { enabled: true },
    });
    expect(enabled.ok()).toBeTruthy();

    const inputs = page.locator('input[type="text"]');
    const keyInput = inputs.first();
    await keyInput.fill(flag.key || key);

    const evaluateBtn = page.getByRole('button', {
      name: /Evaluate|Оценить/i,
    });
    await expect(evaluateBtn.first()).toBeEnabled({ timeout: 5000 });
    await evaluateBtn.first().click();
    await expect(page.getByText(/Result:\s*on|Результат:\s*on/i)).toBeVisible({ timeout: 10000 });
    await expect(page.getByText(/"variantKey":\s*"on"/)).toBeVisible({ timeout: 5000 });
  });
});
