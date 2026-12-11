import { expect, test } from '@playwright/test';

const GATEWAY = process.env['E2E_GATEWAY_URL'] ?? 'http://localhost:8080';
const KEYCLOAK = process.env['E2E_KEYCLOAK_URL'] ?? 'http://localhost:8180';
const LIVE = process.env['E2E_LIVE'] === 'true';

async function getToken(username: string, password: string): Promise<string> {
  const response = await fetch(`${KEYCLOAK}/realms/store-saas/protocol/openid-connect/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'password',
      client_id: 'dev-cli',
      username,
      password,
    }),
  });
  expect(response.ok, `Keycloak password login failed for ${username}`).toBeTruthy();
  const body = (await response.json()) as { access_token: string };
  return body.access_token;
}

async function ensureTenantBUser(): Promise<void> {
  const adminTokenRes = await fetch(`${KEYCLOAK}/realms/master/protocol/openid-connect/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'password',
      client_id: 'admin-cli',
      username: process.env['KEYCLOAK_ADMIN'] ?? 'admin',
      password: process.env['KEYCLOAK_ADMIN_PASSWORD'] ?? 'admin',
    }),
  });
  expect(adminTokenRes.ok, 'Keycloak master admin login failed').toBeTruthy();
  const { access_token: adminToken } = (await adminTokenRes.json()) as { access_token: string };
  const headers = {
    Authorization: `Bearer ${adminToken}`,
    'Content-Type': 'application/json',
  };

  // Ensure existing volumes also emit realm_access.roles via tenant-claims and fullScopeAllowed on dev-cli
  const scopesRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/client-scopes`, { headers });
  const scopes = (await scopesRes.json()) as Array<{
    id: string;
    name: string;
    protocolMappers?: Array<{ name: string }>;
  }>;
  const tenantScope = scopes.find((s) => s.name === 'tenant-claims');
  if (tenantScope && !tenantScope.protocolMappers?.some((m) => m.name === 'realm-roles-mapper')) {
    await fetch(`${KEYCLOAK}/admin/realms/store-saas/client-scopes/${tenantScope.id}/protocol-mappers/models`, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        name: 'realm-roles-mapper',
        protocol: 'openid-connect',
        protocolMapper: 'oidc-usermodel-realm-role-mapper',
        consentRequired: false,
        config: {
          'claim.name': 'realm_access.roles',
          'jsonType.label': 'String',
          multivalued: 'true',
          'id.token.claim': 'true',
          'access.token.claim': 'true',
          'userinfo.token.claim': 'true',
        },
      }),
    });
  }
  const clientsRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/clients?clientId=dev-cli`, { headers });
  const devCli = ((await clientsRes.json()) as Array<{ id: string; fullScopeAllowed?: boolean }>)[0];
  if (devCli && !devCli.fullScopeAllowed) {
    await fetch(`${KEYCLOAK}/admin/realms/store-saas/clients/${devCli.id}`, {
      method: 'PUT',
      headers,
      body: JSON.stringify({ ...devCli, fullScopeAllowed: true }),
    });
  }

  const searchRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/users?username=tenantb_owner&exact=true`, {
    headers,
  });
  const existing = (await searchRes.json()) as Array<{ id: string }>;
  let userId = existing[0]?.id;

  if (!userId) {
    const createRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/users`, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        username: 'tenantb_owner',
        email: 'tenantb@storesaas.local',
        firstName: 'TenantB',
        lastName: 'Owner',
        enabled: true,
        emailVerified: true,
        attributes: {
          business_id: ['99999999-9999-9999-9999-999999999999'],
          branch_ids: ['88888888-8888-8888-8888-888888888881'],
        },
        credentials: [{ type: 'password', value: 'Password123!', temporary: false }],
      }),
    });
    expect(createRes.ok || createRes.status === 409).toBeTruthy();
    const afterRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/users?username=tenantb_owner&exact=true`, {
      headers,
    });
    const after = (await afterRes.json()) as Array<{ id: string }>;
    userId = after[0].id;
  }

  const ownerRoleRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/roles/OWNER`, { headers });
  expect(ownerRoleRes.ok).toBeTruthy();
  const ownerRole = await ownerRoleRes.json();

  const assignRes = await fetch(`${KEYCLOAK}/admin/realms/store-saas/users/${userId}/role-mappings/realm`, {
    method: 'POST',
    headers,
    body: JSON.stringify([ownerRole]),
  });
  expect(assignRes.ok).toBeTruthy();
}

test.describe('StoreSaaS API Gateway Full Lifecycle E2E', () => {
  test.skip(!LIVE, 'Set E2E_LIVE=true against running Docker Compose + microservices stack');

  test('1-6. Product + Supplier -> PO Receipt -> POS Cash Sale -> Profit -> Low Stock Notification -> Tenant Isolation', async ({
    request,
  }) => {
    await ensureTenantBUser();
    const ownerToken = await getToken('owner', 'Password123!');
    const cashierToken = await getToken('cashier', 'Password123!');
    const tenantBToken = await getToken('tenantb_owner', 'Password123!');

    const ownerHeaders = { Authorization: `Bearer ${ownerToken}` };
    const cashierHeaders = { Authorization: `Bearer ${cashierToken}` };
    const tenantBHeaders = { Authorization: `Bearer ${tenantBToken}` };

    const branchId = '22222222-2222-2222-2222-222222222221';
    const uniqueSuffix = Date.now().toString().slice(-6);
    const barcode = `8859${uniqueSuffix}123`;

    // 1. Owner creates Category, Product, Variant, Barcode, Price, Supplier, and Warehouse Location
    const catRes = await request.post(`${GATEWAY}/api/product-service/v1/categories`, {
      headers: ownerHeaders,
      data: { name: `Beverages ${uniqueSuffix}`, slug: `beverages-${uniqueSuffix}`, active: true },
    });
    expect(catRes.ok(), await catRes.text()).toBeTruthy();
    const category = (await catRes.json()).data;

    const prodRes = await request.post(`${GATEWAY}/api/product-service/v1/products`, {
      headers: ownerHeaders,
      data: { name: `Matcha Bottle ${uniqueSuffix}`, categoryId: category.id, active: true },
    });
    expect(prodRes.ok(), await prodRes.text()).toBeTruthy();
    const product = (await prodRes.json()).data;

    const varRes = await request.post(`${GATEWAY}/api/product-service/v1/variants`, {
      headers: ownerHeaders,
      data: { productId: product.id, sku: `E2E-${uniqueSuffix}`, name: 'Standard 500ml', active: true },
    });
    expect(varRes.ok(), await varRes.text()).toBeTruthy();
    const variant = (await varRes.json()).data;

    const barcodeRes = await request.post(`${GATEWAY}/api/product-service/v1/barcodes`, {
      headers: ownerHeaders,
      data: { variantId: variant.id, code: barcode, format: 'EAN13', primaryBarcode: true },
    });
    expect(barcodeRes.ok(), await barcodeRes.text()).toBeTruthy();

    const priceRes = await request.post(`${GATEWAY}/api/product-service/v1/prices`, {
      headers: ownerHeaders,
      data: { variantId: variant.id, sellingPrice: 6.5, costPrice: 3.0, currency: 'USD', active: true },
    });
    expect(priceRes.ok(), await priceRes.text()).toBeTruthy();

    const supRes = await request.post(`${GATEWAY}/api/partner/v1/partners/suppliers`, {
      headers: ownerHeaders,
      data: { code: `SUP-${uniqueSuffix}`, name: `Supplier ${uniqueSuffix}` },
    });
    expect(supRes.ok(), await supRes.text()).toBeTruthy();
    const supplier = (await supRes.json()).data;

    const locRes = await request.post(`${GATEWAY}/api/inventory/v1/inventory/locations`, {
      headers: ownerHeaders,
      data: { branchId, code: `LOC-${uniqueSuffix}`, name: 'Main Shelf', defaultLocation: true },
    });
    expect(locRes.ok(), await locRes.text()).toBeTruthy();
    const location = (await locRes.json()).data;

    // 2. Owner creates, approves, and receives PO (qty 6 -> Stock IN)
    const poRes = await request.post(`${GATEWAY}/api/purchase/v1/purchases/orders`, {
      headers: ownerHeaders,
      data: {
        supplierId: supplier.id,
        branchId,
        currency: 'USD',
        lines: [{ productId: product.id, variantId: variant.id, qtyOrdered: 6, unitCost: 3.0 }],
      },
    });
    expect(poRes.ok(), await poRes.text()).toBeTruthy();
    const po = (await poRes.json()).data;

    const approveRes = await request.post(`${GATEWAY}/api/purchase/v1/purchases/orders/${po.id}/approve`, {
      headers: ownerHeaders,
    });
    expect(approveRes.ok(), await approveRes.text()).toBeTruthy();

    const receiptRes = await request.post(`${GATEWAY}/api/purchase/v1/purchases/receipts`, {
      headers: ownerHeaders,
      data: {
        purchaseOrderId: po.id,
        branchId,
        locationId: location.id,
        confirmImmediately: true,
        lines: [{ productId: product.id, variantId: variant.id, qtyReceived: 6, unitCost: 3.0 }],
      },
    });
    expect(receiptRes.ok(), await receiptRes.text()).toBeTruthy();

    await expect
      .poll(
        async () => {
          const balRes = await request.get(`${GATEWAY}/api/inventory/v1/inventory/balances?productId=${product.id}`, {
            headers: ownerHeaders,
          });
          const items = (await balRes.json()).data.content as Array<{ productId: string; locationId: string; available: number }>;
          return Number(items.find((i) => i.productId === product.id && i.locationId === location.id)?.available ?? 0);
        },
        { timeout: 25_000 },
      )
      .toBe(6);

    // 3. Cashier opens shift (or reuses existing open shift), scans barcode, sells qty 3 by Cash (stock -> 3 <= default reorder 5)
    const shiftsRes = await request.get(`${GATEWAY}/api/sales/v1/sales/shifts?branchId=${branchId}`, {
      headers: cashierHeaders,
    });
    const shifts = ((await shiftsRes.json()).data?.content ?? []) as Array<{ status: string }>;
    if (!shifts.some((s) => s.status === 'OPEN')) {
      const openShiftRes = await request.post(`${GATEWAY}/api/sales/v1/sales/shifts/open`, {
        headers: cashierHeaders,
        data: { branchId, openingCash: 50.0, currency: 'USD' },
      });
      expect(openShiftRes.ok(), await openShiftRes.text()).toBeTruthy();
    }

    const lookupRes = await request.get(`${GATEWAY}/api/product-service/v1/barcodes/lookup?code=${barcode}`, {
      headers: cashierHeaders,
    });
    expect(lookupRes.ok(), await lookupRes.text()).toBeTruthy();
    const lookup = (await lookupRes.json()).data;
    expect(lookup.variantId).toBe(variant.id);

    const saleRes = await request.post(`${GATEWAY}/api/sales/v1/sales/orders`, {
      headers: cashierHeaders,
      data: {
        branchId,
        locationId: location.id,
        currency: 'USD',
        orderDiscountAmount: 0,
        taxAmount: 0,
        paymentMethod: 'CASH',
        lines: [
          {
            productId: product.id,
            variantId: variant.id,
            qty: 3,
            lineDiscount: 0,
            fallbackUnitPrice: 6.5,
            fallbackUnitCost: 3.0,
            fallbackProductName: `Matcha Bottle ${uniqueSuffix}`,
          },
        ],
      },
    });
    expect(saleRes.ok(), await saleRes.text()).toBeTruthy();
    const saleOrder = (await saleRes.json()).data;

    await expect
      .poll(
        async () => {
          const orderRes = await request.get(`${GATEWAY}/api/sales/v1/sales/orders/${saleOrder.id}`, {
            headers: ownerHeaders,
          });
          return (await orderRes.json()).data.status;
        },
        { timeout: 25_000 },
      )
      .toBe('COMPLETED');

    await expect
      .poll(
        async () => {
          const balRes = await request.get(`${GATEWAY}/api/inventory/v1/inventory/balances?productId=${product.id}`, {
            headers: ownerHeaders,
          });
          const items = (await balRes.json()).data.content as Array<{ productId: string; locationId: string; available: number }>;
          return Number(items.find((i) => i.productId === product.id && i.locationId === location.id)?.available ?? -1);
        },
        { timeout: 25_000 },
      )
      .toBe(3);

    // 4. Reporting dashboard reflects revenue & gross profit
    await expect
      .poll(
        async () => {
          const dashRes = await request.get(`${GATEWAY}/api/reporting/v1/reports/dashboard`, { headers: ownerHeaders });
          const dash = (await dashRes.json()).data;
          return Number(dash.grossProfit);
        },
        { timeout: 25_000 },
      )
      .toBeGreaterThan(0);

    // 5. Low-stock notification generated when available drops <= 5
    await expect
      .poll(
        async () => {
          const notifRes = await request.get(`${GATEWAY}/api/notification/v1/notifications`, { headers: ownerHeaders });
          const items = (await notifRes.json()).data.content as Array<{ eventType: string; referenceId?: string }>;
          return items.some((n) => n.eventType === 'inventory.stock-low.v1' && n.referenceId === product.id);
        },
        { timeout: 25_000 },
      )
      .toBe(true);

    // 6. Cross-tenant isolation: Tenant B cannot access any Tenant A product, sale, balance, dashboard, or notification
    const crossProdRes = await request.get(`${GATEWAY}/api/product-service/v1/products/${product.id}`, {
      headers: tenantBHeaders,
    });
    expect(crossProdRes.status()).toBe(404);

    const tenantBProds = await request.get(`${GATEWAY}/api/product-service/v1/products`, { headers: tenantBHeaders });
    expect(((await tenantBProds.json()).data.content as Array<{ id: string }>).some((p) => p.id === product.id)).toBe(false);

    const tenantBSaleRes = await request.get(`${GATEWAY}/api/sales/v1/sales/orders/${saleOrder.id}`, {
      headers: tenantBHeaders,
    });
    expect(tenantBSaleRes.status()).toBe(404);

    const tenantBBalances = await request.get(`${GATEWAY}/api/inventory/v1/inventory/balances`, { headers: tenantBHeaders });
    expect(
      ((await tenantBBalances.json()).data.content as Array<{ productId: string }>).some((b) => b.productId === product.id),
    ).toBe(false);

    const tenantBDash = await request.get(`${GATEWAY}/api/reporting/v1/reports/dashboard`, { headers: tenantBHeaders });
    expect((await tenantBDash.json()).data.totalSalesCount).toBe(0);

    const tenantBNotifs = await request.get(`${GATEWAY}/api/notification/v1/notifications`, { headers: tenantBHeaders });
    expect(
      ((await tenantBNotifs.json()).data.content as Array<{ referenceId?: string }>).some((n) => n.referenceId === product.id),
    ).toBe(false);
  });
});
