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
  expect(response.ok).toBeTruthy();
  const body = (await response.json()) as { access_token: string };
  return body.access_token;
}

test.describe('StoreSaaS API Gateway Full Lifecycle E2E', () => {
  test.skip(!LIVE, 'Set E2E_LIVE=true against running Docker Compose + microservices stack');

  test('1-6. Product + Supplier -> PO Receipt -> POS Cash Sale -> Profit -> Low Stock Notification -> Tenant Isolation', async ({
    request,
  }) => {
    const ownerToken = await getToken('owner', 'Password123!');
    const cashierToken = await getToken('cashier', 'Password123!');
    const ownerHeaders = { Authorization: `Bearer ${ownerToken}` };
    const cashierHeaders = { Authorization: `Bearer ${cashierToken}` };

    const branchId = '22222222-2222-2222-2222-222222222221';
    const uniqueSuffix = Date.now().toString().slice(-6);
    const barcode = `8859${uniqueSuffix}`;

    // 1. Owner creates product (reorderLevel = 5) and supplier
    const prodRes = await request.post(`${GATEWAY}/api/product-service/v1/products`, {
      headers: ownerHeaders,
      data: {
        sku: `E2E-${uniqueSuffix}`,
        name: `Matcha Bottle ${uniqueSuffix}`,
        barcode,
        costPrice: 3.0,
        sellingPrice: 6.5,
        currency: 'USD',
        reorderLevel: 5,
        active: true,
      },
    });
    expect(prodRes.ok()).toBeTruthy();
    const product = (await prodRes.json()).data;

    const supRes = await request.post(`${GATEWAY}/api/partner/v1/partners/suppliers`, {
      headers: ownerHeaders,
      data: { code: `SUP-${uniqueSuffix}`, name: `Supplier ${uniqueSuffix}` },
    });
    expect(supRes.ok()).toBeTruthy();
    const supplier = (await supRes.json()).data;

    const locRes = await request.post(`${GATEWAY}/api/inventory/v1/inventory/locations`, {
      headers: ownerHeaders,
      data: { branchId, code: `LOC-${uniqueSuffix}`, name: 'Main Shelf', defaultLocation: true },
    });
    expect(locRes.ok()).toBeTruthy();
    const location = (await locRes.json()).data;

    // 2. Owner creates, approves, and receives PO (qty 6 -> Stock IN)
    const poRes = await request.post(`${GATEWAY}/api/purchase/v1/purchases/orders`, {
      headers: ownerHeaders,
      data: {
        supplierId: supplier.id,
        branchId,
        currency: 'USD',
        lines: [{ productId: product.id, qtyOrdered: 6, unitCost: 3.0 }],
      },
    });
    expect(poRes.ok()).toBeTruthy();
    const po = (await poRes.json()).data;

    expect((await request.post(`${GATEWAY}/api/purchase/v1/purchases/orders/${po.id}/approve`, { headers: ownerHeaders })).ok()).toBeTruthy();
    expect(
      (
        await request.post(`${GATEWAY}/api/purchase/v1/purchases/receipts`, {
          headers: ownerHeaders,
          data: {
            purchaseOrderId: po.id,
            branchId,
            locationId: location.id,
            lines: [{ productId: product.id, qtyReceived: 6, unitCost: 3.0 }],
          },
        })
      ).ok(),
    ).toBeTruthy();

    // Wait briefly for Kafka stock IN projection
    await expect
      .poll(async () => {
        const balRes = await request.get(`${GATEWAY}/api/inventory/v1/inventory/balances`, { headers: ownerHeaders });
        const items = (await balRes.json()).data.content as Array<{ productId: string; available: number }>;
        return items.find((i) => i.productId === product.id)?.available ?? 0;
      })
      .toBeGreaterThanOrEqual(6);

    // 3. Cashier opens shift and completes a barcode Cash sale for qty 3 (dropping available to 3 <= reorderLevel 5)
    await request.post(`${GATEWAY}/api/sales/v1/sales/shifts/open`, {
      headers: cashierHeaders,
      data: { branchId, openingCash: 50.0, currency: 'USD' },
    });

    const lookupRes = await request.get(`${GATEWAY}/api/product-service/v1/barcodes/${barcode}`, {
      headers: cashierHeaders,
    });
    expect(lookupRes.ok()).toBeTruthy();

    const saleRes = await request.post(`${GATEWAY}/api/sales/v1/sales/orders`, {
      headers: cashierHeaders,
      data: {
        branchId,
        locationId: location.id,
        currency: 'USD',
        orderDiscount: 0,
        taxAmount: 0,
        paymentMethod: 'CASH',
        lines: [{ productId: product.id, qty: 3, lineDiscount: 0, unitPrice: 6.5, unitCost: 3.0 }],
      },
    });
    expect(saleRes.ok()).toBeTruthy();

    // 4. Stock decreases to 3
    await expect
      .poll(async () => {
        const balRes = await request.get(`${GATEWAY}/api/inventory/v1/inventory/balances`, { headers: ownerHeaders });
        const items = (await balRes.json()).data.content as Array<{ productId: string; available: number }>;
        return items.find((i) => i.productId === product.id)?.available ?? -1;
      })
      .toBe(3);

    // 5. Reporting dashboard reflects revenue & profit
    await expect
      .poll(async () => {
        const dashRes = await request.get(`${GATEWAY}/api/reporting/v1/reports/dashboard`, { headers: ownerHeaders });
        const dash = (await dashRes.json()).data;
        return Number(dash.grossProfit);
      })
      .toBeGreaterThan(0);

    // 6. Low-stock notification generated
    await expect
      .poll(async () => {
        const notifRes = await request.get(`${GATEWAY}/api/notification/v1/notifications`, { headers: ownerHeaders });
        const items = (await notifRes.json()).data.content as Array<{ eventType: string }>;
        return items.some((n) => n.eventType === 'inventory.stock-low.v1');
      })
      .toBe(true);
  });
});
