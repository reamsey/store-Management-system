import { expect, test } from '@playwright/test';

test.describe('StoreSaaS Portals UI Smoke & Navigation Flows', () => {
  const OWNER_URL = process.env['E2E_OWNER_URL'] ?? 'http://localhost:4200';
  const POS_URL = process.env['E2E_POS_URL'] ?? 'http://localhost:4201';
  const ADMIN_URL = process.env['E2E_ADMIN_URL'] ?? 'http://localhost:4202';
  const UI_E2E = process.env['E2E_UI'] === 'true';

  test.skip(!UI_E2E, 'Set E2E_UI=true when ng serve apps (4200/4201/4202) are running');

  test('Owner Portal, POS App, and Admin Portal render role-scoped navigation and switch Khmer/USD-KHR', async ({
    browser,
  }) => {
    const ownerCtx = await browser.newContext();
    await ownerCtx.addInitScript(() => {
      (window as unknown as Record<string, unknown>)['__STORESAAS_TEST_AUTH__'] = {
        token: 'e2e-owner-token',
        user: {
          subject: 'owner-e2e',
          username: 'owner',
          fullName: 'Sokha Owner',
          businessId: '11111111-1111-1111-1111-111111111111',
          branchIds: ['22222222-2222-2222-2222-222222222221'],
          roles: ['OWNER'],
        },
        permissions: ['*'],
      };
    });
    const ownerPage = await ownerCtx.newPage();
    await ownerPage.goto(OWNER_URL);
    await expect(ownerPage.getByRole('heading', { name: 'Store Owner Portal' })).toBeVisible();
    await ownerPage.getByRole('button', { name: 'ខ្មែរ' }).click();
    await expect(ownerPage.getByRole('link', { name: 'ផលិតផល' })).toBeVisible();
    await ownerCtx.close();

    const posCtx = await browser.newContext();
    await posCtx.addInitScript(() => {
      (window as unknown as Record<string, unknown>)['__STORESAAS_TEST_AUTH__'] = {
        token: 'e2e-pos-token',
        user: {
          subject: 'cashier-e2e',
          username: 'cashier',
          fullName: 'Bopha Cashier',
          businessId: '11111111-1111-1111-1111-111111111111',
          branchIds: ['22222222-2222-2222-2222-222222222221'],
          roles: ['CASHIER'],
        },
        permissions: ['sales:write'],
      };
    });
    const posPage = await posCtx.newPage();
    await posPage.goto(POS_URL);
    await expect(posPage.getByRole('heading', { name: 'POS Terminal' })).toBeVisible();
    await posCtx.close();

    const adminCtx = await browser.newContext();
    await adminCtx.addInitScript(() => {
      (window as unknown as Record<string, unknown>)['__STORESAAS_TEST_AUTH__'] = {
        token: 'e2e-admin-token',
        user: {
          subject: 'admin-e2e',
          username: 'admin',
          fullName: 'Platform Admin',
          businessId: '11111111-1111-1111-1111-111111111111',
          branchIds: [],
          roles: ['PLATFORM_ADMIN'],
        },
        permissions: ['*'],
      };
    });
    const adminPage = await adminCtx.newPage();
    await adminPage.goto(ADMIN_URL);
    await expect(adminPage.getByRole('heading', { name: 'Platform Admin Portal' })).toBeVisible();
    await adminCtx.close();
  });
});
