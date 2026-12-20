import { test, expect } from '@playwright/test';
import {
  ensureFlagExists,
  enableFlagForEval,
  getBackendUrl,
} from '../helpers/api';

const EXPECTED_VARIANT = 'control';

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
    const created = await ensureFlagExists(request);
    expect(created, 'failed to create a flag for Debug Console').not.toBeNull();

    const enabled = await enableFlagForEval(request, created!.id, created!.apiKey);
    expect(enabled, 'failed to enable flag for evaluation').toBe(true);

    const headers: Record<string, string> = { 'Content-Type': 'application/json' };
    if (created!.apiKey) headers['X-API-Key'] = created!.apiKey;

    await expect
      .poll(
        async () => {
          const response = await request.post(`${getBackendUrl()}/api/v1/evaluation`, {
            headers,
            data: {
              flagID: created!.id,
              entityID: 'e2e_debug_console',
              entityType: 'user',
              enableDebug: false,
            },
          });
          if (response.status() !== 200) return null;
          const body = (await response.json()) as { variantKey?: string };
          return body.variantKey ?? null;
        },
        { timeout: 15000 }
      )
      .toBe(EXPECTED_VARIANT);

    if (created!.apiKey) {
      await page.addInitScript(
        (key: string) => {
          localStorage.setItem('api_key', key);
        },
        created!.apiKey
      );
    }

    await page.goto(`/debug?flagKey=${encodeURIComponent(created!.key)}`);
    await page.waitForLoadState('domcontentloaded');

    const keyInput = page.locator('input[type="text"]').first();
    await expect(keyInput).toBeVisible({ timeout: 15000 });
    await keyInput.fill(created!.key);

    const evaluateBtn = page.getByRole('button', { name: /Evaluate|Оценить/i }).first();
    await expect(evaluateBtn).toBeEnabled({ timeout: 5000 });
    await evaluateBtn.click();

    await expect(
      page.getByText(new RegExp(`(Result|Результат):\\s*${EXPECTED_VARIANT}`))
    ).toBeVisible({ timeout: 10000 });

    const resultJson = page.locator('pre');
    await expect(resultJson).toBeVisible();
    await expect(resultJson).toContainText(`"variantKey": "${EXPECTED_VARIANT}"`);
  });
});
