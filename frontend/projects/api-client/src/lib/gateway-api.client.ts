import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  API_GATEWAY_URL,
  ApiResponse,
  BranchDto,
  BrandDto,
  BusinessDto,
  BusinessSettingsDto,
  CashierShiftDto,
  CategoryDto,
  CreateCatalogProductInput,
  CreateUserInput,
  CustomerDto,
  DailyClosingReportDto,
  DashboardSummary,
  NotificationDto,
  PageParams,
  PageResponse,
  PaymentDto,
  PlanDto,
  ProductDto,
  ProfitReport,
  PurchaseOrderDto,
  PurchaseReportRowDto,
  RawBackendProduct,
  RoleAssignmentDto,
  RoleDto,
  SaleOrderDto,
  SalesReportRowDto,
  SalesReturnDto,
  StockBalanceDto,
  StockMovementDto,
  StockSnapshotDto,
  SubscriptionDto,
  SupplierDto,
  UnitDto,
  UpdateBusinessSettingsRequest,
  UpdateCatalogProductInput,
  UpdateUserInput,
  UserProfileDto,
} from './models';
import { catchError, forkJoin, of, switchMap, throwError } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class GatewayApiClient {
  private readonly http = inject(HttpClient);
  private readonly gatewayUrl = inject(API_GATEWAY_URL);

  private url(service: string, path: string): string {
    return `${this.gatewayUrl}/api/${service}${path}`;
  }

  private unwrap<T>(obs: Observable<ApiResponse<T>>): Observable<T> {
    return obs.pipe(map((r) => r.data));
  }

  private pageParams(params?: PageParams): HttpParams {
    let httpParams = new HttpParams();
    if (!params) {
      return httpParams;
    }
    if (params.page !== undefined) httpParams = httpParams.set('page', params.page);
    if (params.size !== undefined) httpParams = httpParams.set('size', params.size);
    if (params.sortBy) httpParams = httpParams.set('sortBy', params.sortBy);
    if (params.direction) httpParams = httpParams.set('direction', params.direction);
    if (params.q) httpParams = httpParams.set('q', params.q);
    return httpParams;
  }

  // Access Control
  getMyPermissions(): Observable<string[]> {
    return this.unwrap(
      this.http.get<ApiResponse<{ permissions: string[] }>>(this.url('access-control', '/v1/access-control/me/permissions')),
    ).pipe(map((d) => d.permissions ?? []));
  }

  listRoles(): Observable<RoleDto[]> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<RoleDto> | RoleDto[]>>(this.url('access-control', '/v1/access-control/roles'), {
        params: new HttpParams().set('size', 100),
      }),
    ).pipe(map((res) => (Array.isArray(res) ? res : res.content ?? [])));
  }

  seedDefaultRoles(): Observable<RoleDto[]> {
    return this.unwrap(
      this.http.post<ApiResponse<RoleDto[]>>(this.url('access-control', '/v1/access-control/roles/seed-defaults'), {}),
    );
  }

  listRoleAssignments(userId?: string): Observable<RoleAssignmentDto[]> {
    let params = new HttpParams().set('size', 100);
    if (userId) params = params.set('userId', userId);
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<RoleAssignmentDto>>>(
        this.url('access-control', '/v1/access-control/assignments'),
        { params },
      ),
    ).pipe(map((r) => r.content ?? []));
  }

  assignRole(userId: string, roleId: string): Observable<RoleAssignmentDto> {
    return this.unwrap(
      this.http.post<ApiResponse<RoleAssignmentDto>>(this.url('access-control', '/v1/access-control/assignments'), {
        userId,
        roleId,
      }),
    );
  }

  removeRoleAssignment(assignmentId: string): Observable<void> {
    return this.http.delete<void>(this.url('access-control', `/v1/access-control/assignments/${assignmentId}`));
  }

  // Reference Data
  listExchangeRates(): Observable<Array<{ baseCurrency: string; targetCurrency: string; rate: number }>> {
    return this.unwrap(
      this.http.get<ApiResponse<Array<{ baseCurrency: string; targetCurrency: string; rate: number }>>>(
        this.url('reference-data', '/v1/exchange-rates'),
      ),
    );
  }

  // Products
  listProducts(params?: PageParams): Observable<PageResponse<ProductDto>> {
    let httpParams = this.pageParams(params);
    if (params?.q) {
      httpParams = httpParams.set('query', params.q);
    }
    if (params?.categoryId) {
      httpParams = httpParams.set('categoryId', params.categoryId);
    }
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<RawBackendProduct>>>(this.url('product-service', '/v1/products'), {
        params: httpParams,
      }),
    ).pipe(
      map((res) => ({
        ...res,
        content: res.content.map((p) => this.normalizeProduct(p)),
      })),
    );
  }

  createCategory(name: string, slug?: string, description?: string): Observable<CategoryDto> {
    const cleanSlug = slug?.trim() || undefined;
    return this.unwrap(
      this.http.post<ApiResponse<CategoryDto>>(this.url('product-service', '/v1/categories'), {
        name: name.trim(),
        slug: cleanSlug,
        description: description?.trim() || undefined,
        active: true,
      }),
    );
  }

  updateCategory(
    id: string,
    body: { name: string; slug?: string; description?: string; active?: boolean },
  ): Observable<CategoryDto> {
    return this.unwrap(
      this.http.put<ApiResponse<CategoryDto>>(this.url('product-service', `/v1/categories/${id}`), {
        name: body.name.trim(),
        slug: body.slug?.trim() || undefined,
        description: body.description?.trim() || undefined,
        active: body.active ?? true,
      }),
    );
  }

  deleteCategory(id: string): Observable<void> {
    return this.http.delete<void>(this.url('product-service', `/v1/categories/${id}`));
  }

  createProduct(body: Partial<ProductDto>): Observable<ProductDto> {
    return this.unwrap(
      this.http.post<ApiResponse<RawBackendProduct>>(this.url('product-service', '/v1/products'), body),
    ).pipe(map((p) => this.normalizeProduct(p)));
  }

  updateCatalogProduct(input: UpdateCatalogProductInput): Observable<void> {
    const currency = input.currency ?? 'USD';
    const calls: Array<Observable<unknown>> = [
      this.unwrap(
        this.http.put<ApiResponse<RawBackendProduct>>(this.url('product-service', `/v1/products/${input.id}`), {
          name: input.name,
          categoryId: input.categoryId,
          unitId: input.unitId ?? null,
          primaryImageMediaId: input.primaryImageMediaId,
          active: true,
        }),
      ),
    ];
    if (input.variantId) {
      calls.push(
        this.unwrap(
          this.http.put<ApiResponse<unknown>>(this.url('product-service', `/v1/variants/${input.variantId}`), {
            sku: input.sku,
            name: input.name,
            active: true,
          }),
        ),
      );
      if (input.priceId) {
        calls.push(
          this.unwrap(
            this.http.put<ApiResponse<unknown>>(this.url('product-service', `/v1/prices/${input.priceId}`), {
              sellingPrice: input.sellingPrice,
              costPrice: input.costPrice,
              currency,
              active: true,
            }),
          ),
        );
      } else {
        calls.push(
          this.unwrap(
            this.http.post<ApiResponse<unknown>>(this.url('product-service', '/v1/prices'), {
              variantId: input.variantId,
              sellingPrice: input.sellingPrice,
              costPrice: input.costPrice,
              currency,
              active: true,
            }),
          ),
        );
      }
      if (input.barcode && input.barcodeId) {
        calls.push(
          this.unwrap(
            this.http.put<ApiResponse<unknown>>(this.url('product-service', `/v1/barcodes/${input.barcodeId}`), {
              code: input.barcode,
              format: 'EAN13',
              primaryBarcode: true,
            }),
          ),
        );
      } else if (input.barcode) {
        calls.push(
          this.unwrap(
            this.http.post<ApiResponse<unknown>>(this.url('product-service', '/v1/barcodes'), {
              variantId: input.variantId,
              code: input.barcode,
              format: 'EAN13',
              primaryBarcode: true,
            }),
          ),
        );
      }
    }
    return forkJoin(calls).pipe(map(() => undefined));
  }

  deleteProduct(id: string): Observable<void> {
    return this.http.delete<void>(this.url('product-service', `/v1/products/${id}`));
  }

  createCatalogProduct(input: CreateCatalogProductInput): Observable<ProductDto> {
    const currency = input.currency ?? 'USD';
    return this.unwrap(
      this.http.post<ApiResponse<RawBackendProduct>>(this.url('product-service', '/v1/products'), {
        name: input.name,
        categoryId: input.categoryId,
        unitId: input.unitId ?? null,
        primaryImageMediaId: input.primaryImageMediaId,
        active: true,
      }),
    ).pipe(
      switchMap((product) =>
        this.unwrap(
          this.http.post<ApiResponse<{ id: string; sku: string; name: string }>>(
            this.url('product-service', '/v1/variants'),
            { productId: product.id, sku: input.sku, name: input.name, active: true },
          ),
        ).pipe(
          switchMap((variant) => {
            const createBarcode$: Observable<unknown> = input.barcode
              ? this.unwrap(
                  this.http.post<ApiResponse<{ code: string }>>(this.url('product-service', '/v1/barcodes'), {
                    variantId: variant.id,
                    code: input.barcode,
                    format: 'EAN13',
                    primaryBarcode: true,
                  }),
                )
              : of(null);

            return createBarcode$.pipe(
              switchMap(() =>
                this.unwrap(
                  this.http.post<ApiResponse<unknown>>(this.url('product-service', '/v1/prices'), {
                    variantId: variant.id,
                    sellingPrice: input.sellingPrice,
                    costPrice: input.costPrice,
                    currency,
                    active: true,
                  }),
                ),
              ),
              map(
                (): ProductDto => ({
                  id: product.id,
                  variantId: variant.id,
                  sku: variant.sku,
                  name: product.name,
                  barcode: input.barcode,
                  categoryId: product.categoryId,
                  unitId: product.unitId ?? input.unitId,
                  costPrice: input.costPrice,
                  sellingPrice: input.sellingPrice,
                  currency,
                  active: true,
                  imageMediaId: product.primaryImageMediaId ?? input.primaryImageMediaId,
                }),
              ),
            );
          }),
          catchError((err) =>
            this.deleteProduct(product.id).pipe(
              catchError(() => of(null)),
              switchMap(() => throwError(() => err)),
            ),
          ),
        ),
      ),
    );
  }

  lookupByBarcode(barcode: string): Observable<ProductDto> {
    return this.unwrap(
      this.http.get<
        ApiResponse<{
          productId: string;
          productName: string;
          variantId: string;
          sku: string;
          barcode: string;
          active: boolean;
          prices?: Array<{ sellingPrice: number; costPrice: number; currency: 'USD' | 'KHR'; active?: boolean }>;
        }>
      >(this.url('product-service', '/v1/barcodes/lookup'), {
        params: new HttpParams().set('code', barcode),
      }),
    ).pipe(
      map((res) => {
        const price = res.prices?.find((p) => p.active !== false) ?? res.prices?.[0];
        return {
          id: res.productId,
          variantId: res.variantId,
          sku: res.sku,
          name: res.productName,
          barcode: res.barcode,
          costPrice: Number(price?.costPrice ?? 0),
          sellingPrice: Number(price?.sellingPrice ?? 0),
          currency: price?.currency ?? 'USD',
          active: res.active,
        };
      }),
    );
  }

  private normalizeProduct(raw: RawBackendProduct): ProductDto {
    const primaryVariant = raw.variants?.[0];
    const primaryPrice =
      primaryVariant?.prices?.find((p) => p.active !== false) ?? primaryVariant?.prices?.[0];
    const primaryBarcode =
      primaryVariant?.barcodes?.find((b) => b.primaryBarcode) ?? primaryVariant?.barcodes?.[0];
    return {
      id: raw.id,
      variantId: primaryVariant?.id,
      priceId: primaryPrice?.id,
      barcodeId: primaryBarcode?.id,
      sku: primaryVariant?.sku ?? raw.sku ?? '-',
      name: raw.name,
      barcode: primaryBarcode?.code ?? raw.barcode,
      categoryId: raw.categoryId,
      brandId: raw.brandId,
      unitId: raw.unitId,
      costPrice: Number(primaryPrice?.costPrice ?? raw.costPrice ?? 0),
      sellingPrice: Number(primaryPrice?.sellingPrice ?? raw.sellingPrice ?? 0),
      currency: primaryPrice?.currency ?? raw.currency ?? 'USD',
      active: raw.active,
      imageMediaId: raw.primaryImageMediaId ?? primaryVariant?.imageMediaId,
    };
  }

  listCategories(): Observable<PageResponse<CategoryDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<CategoryDto>>>(this.url('product-service', '/v1/categories'), {
        params: new HttpParams().set('size', 100),
      }),
    );
  }

  listBrands(): Observable<PageResponse<BrandDto>> {
    return this.unwrap(this.http.get<ApiResponse<PageResponse<BrandDto>>>(this.url('product-service', '/v1/brands')));
  }

  listUnits(activeOnly = true): Observable<UnitDto[]> {
    return this.unwrap(
      this.http.get<ApiResponse<UnitDto[]>>(this.url('reference-data', '/v1/units'), {
        params: new HttpParams().set('activeOnly', activeOnly),
      }),
    );
  }

  createUnit(body: {
    code: string;
    nameEn: string;
    nameKm: string;
    baseUnitCode?: string;
    conversionToBase: number;
    active?: boolean;
  }): Observable<UnitDto> {
    return this.unwrap(this.http.post<ApiResponse<UnitDto>>(this.url('reference-data', '/v1/units'), body));
  }

  updateUnit(
    id: string,
    body: {
      code: string;
      nameEn: string;
      nameKm: string;
      baseUnitCode?: string;
      conversionToBase: number;
      active?: boolean;
    },
  ): Observable<UnitDto> {
    return this.unwrap(this.http.put<ApiResponse<UnitDto>>(this.url('reference-data', `/v1/units/${id}`), body));
  }

  deleteUnit(id: string): Observable<void> {
    return this.http.delete<void>(this.url('reference-data', `/v1/units/${id}`));
  }

  // Media
  uploadMedia(
    ownerType: string,
    ownerId: string | undefined,
    file: File,
    bucketAlias?: string,
  ): Observable<{ id: string; downloadUrl?: string; thumbnailDownloadUrl?: string }> {
    const formData = new FormData();
    formData.append('ownerType', ownerType);
    if (ownerId) {
      formData.append('ownerId', ownerId);
    }
    if (bucketAlias) {
      formData.append('bucketAlias', bucketAlias);
    }
    formData.append('file', file);
    return this.unwrap(
      this.http.post<ApiResponse<{ id: string; downloadUrl?: string; thumbnailDownloadUrl?: string }>>(
        this.url('media', '/v1/media/upload'),
        formData,
      ),
    );
  }

  // Partners
  listSuppliers(params?: PageParams): Observable<PageResponse<SupplierDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<SupplierDto>>>(this.url('partner', '/v1/partners/suppliers'), {
        params: this.pageParams(params),
      }),
    );
  }

  createSupplier(body: Partial<SupplierDto>): Observable<SupplierDto> {
    return this.unwrap(this.http.post<ApiResponse<SupplierDto>>(this.url('partner', '/v1/partners/suppliers'), body));
  }

  listCustomers(params?: PageParams): Observable<PageResponse<CustomerDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<CustomerDto>>>(this.url('partner', '/v1/partners/customers'), {
        params: this.pageParams(params),
      }),
    );
  }

  quickCreateCustomer(name: string, phone?: string): Observable<CustomerDto> {
    return this.unwrap(
      this.http.post<ApiResponse<CustomerDto>>(this.url('partner', '/v1/partners/customers/quick'), { name, phone }),
    );
  }

  // Purchases
  listPurchaseOrders(params?: PageParams): Observable<PageResponse<PurchaseOrderDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<PurchaseOrderDto>>>(this.url('purchase', '/v1/purchases/orders'), {
        params: this.pageParams(params),
      }),
    );
  }

  createPurchaseOrder(body: unknown): Observable<PurchaseOrderDto> {
    return this.unwrap(this.http.post<ApiResponse<PurchaseOrderDto>>(this.url('purchase', '/v1/purchases/orders'), body));
  }

  approvePurchaseOrder(poId: string): Observable<PurchaseOrderDto> {
    return this.unwrap(
      this.http.post<ApiResponse<PurchaseOrderDto>>(this.url('purchase', `/v1/purchases/orders/${poId}/approve`), {}),
    );
  }

  receiveGoods(body: unknown): Observable<unknown> {
    return this.unwrap(this.http.post<ApiResponse<unknown>>(this.url('purchase', '/v1/purchases/receipts'), body));
  }

  // Inventory
  listLocations(): Observable<PageResponse<{ id: string; code: string; name: string; branchId: string }>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<{ id: string; code: string; name: string; branchId: string }>>>(
        this.url('inventory', '/v1/inventory/locations'),
      ),
    );
  }

  listStockBalances(params?: PageParams): Observable<PageResponse<StockBalanceDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<StockBalanceDto>>>(this.url('inventory', '/v1/inventory/balances'), {
        params: this.pageParams(params),
      }),
    );
  }

  listStockMovements(params?: PageParams): Observable<PageResponse<StockMovementDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<StockMovementDto>>>(this.url('inventory', '/v1/inventory/movements'), {
        params: this.pageParams(params),
      }),
    );
  }

  adjustStock(body: {
    locationId: string;
    productId: string;
    variantId?: string;
    deltaQty: number;
    reason: string;
  }): Observable<unknown> {
    return this.unwrap(
      this.http.post<ApiResponse<unknown>>(this.url('inventory', '/v1/inventory/adjustments'), body),
    );
  }

  // Sales & POS
  listShifts(params?: PageParams): Observable<PageResponse<CashierShiftDto>> {
    let httpParams = this.pageParams(params);
    if (params?.branchId) httpParams = httpParams.set('branchId', params.branchId);
    if (params?.mineOnly) httpParams = httpParams.set('mineOnly', true);
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<CashierShiftDto>>>(this.url('sales', '/v1/sales/shifts'), {
        params: httpParams,
      }),
    );
  }

  getCurrentShift(branchId?: string): Observable<CashierShiftDto | null> {
    let params = new HttpParams();
    if (branchId) params = params.set('branchId', branchId);
    return this.unwrap(
      this.http.get<ApiResponse<CashierShiftDto | null>>(this.url('sales', '/v1/sales/shifts/current'), { params }),
    );
  }

  openShift(
    branchId: string,
    openingCashUsd: number,
    currency: 'USD' | 'KHR',
    openingCashKhr = 0,
    exchangeRate = 4050,
  ): Observable<CashierShiftDto> {
    const usd = Number(openingCashUsd || 0);
    const khr = Number(openingCashKhr || 0);
    const rate = Number(exchangeRate || 4050);
    const openingCash = Number((usd + khr / rate).toFixed(2));
    return this.unwrap(
      this.http.post<ApiResponse<CashierShiftDto>>(this.url('sales', '/v1/sales/shifts/open'), {
        branchId,
        openingCash,
        openingCashUsd: usd,
        openingCashKhr: khr,
        exchangeRate: rate,
        currency,
      }),
    );
  }

  closeShift(shiftId: string, countedCash: number): Observable<CashierShiftDto> {
    return this.unwrap(
      this.http.post<ApiResponse<CashierShiftDto>>(this.url('sales', `/v1/sales/shifts/${shiftId}/close`), { countedCash }),
    );
  }

  createSaleOrder(body: unknown): Observable<SaleOrderDto> {
    return this.unwrap(this.http.post<ApiResponse<SaleOrderDto>>(this.url('sales', '/v1/sales/orders'), body));
  }

  getSaleOrder(id: string): Observable<SaleOrderDto> {
    return this.unwrap(this.http.get<ApiResponse<SaleOrderDto>>(this.url('sales', `/v1/sales/orders/${id}`)));
  }

  listSaleOrders(params?: PageParams): Observable<PageResponse<SaleOrderDto>> {
    let httpParams = this.pageParams(params);
    if (params?.status) httpParams = httpParams.set('status', params.status);
    if (params?.branchId) httpParams = httpParams.set('branchId', params.branchId);
    if (params?.shiftId) httpParams = httpParams.set('shiftId', params.shiftId);
    if (params?.productId) httpParams = httpParams.set('productId', params.productId);
    if (params?.invoiceNumber) httpParams = httpParams.set('invoiceNumber', params.invoiceNumber);
    if (params?.mineOnly) httpParams = httpParams.set('mineOnly', true);
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<SaleOrderDto>>>(this.url('sales', '/v1/sales/orders'), {
        params: httpParams,
      }),
    );
  }

  listSalesReturns(params?: PageParams & { saleOrderId?: string }): Observable<PageResponse<SalesReturnDto>> {
    let httpParams = this.pageParams(params);
    if (params?.saleOrderId) httpParams = httpParams.set('saleOrderId', params.saleOrderId);
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<SalesReturnDto>>>(this.url('sales', '/v1/sales/returns'), {
        params: httpParams,
      }),
    );
  }

  createSalesReturn(body: unknown): Observable<unknown> {
    return this.unwrap(this.http.post<ApiResponse<unknown>>(this.url('sales', '/v1/sales/returns'), body));
  }

  // Payments
  listPayments(params?: PageParams): Observable<PageResponse<PaymentDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<PaymentDto>>>(this.url('payment', '/v1/payments'), {
        params: this.pageParams(params),
      }),
    );
  }

  confirmKhqrPayment(paymentId: string): Observable<PaymentDto> {
    return this.unwrap(
      this.http.post<ApiResponse<PaymentDto>>(this.url('payment', `/v1/payments/${paymentId}/khqr/confirm`), {}),
    );
  }

  // Reporting
  private reportParams(fromDate?: string, toDate?: string, branchId?: string): HttpParams {
    let params = new HttpParams();
    if (fromDate) params = params.set('fromDate', fromDate);
    if (toDate) params = params.set('toDate', toDate);
    if (branchId) params = params.set('branchId', branchId);
    return params;
  }

  getDashboard(fromDate?: string, toDate?: string, branchId?: string): Observable<DashboardSummary> {
    return this.unwrap(
      this.http.get<ApiResponse<DashboardSummary>>(this.url('reporting', '/v1/reports/dashboard'), {
        params: this.reportParams(fromDate, toDate, branchId),
      }),
    );
  }

  getSalesReport(fromDate?: string, toDate?: string, branchId?: string): Observable<SalesReportRowDto[]> {
    return this.unwrap(
      this.http.get<ApiResponse<SalesReportRowDto[]>>(this.url('reporting', '/v1/reports/sales'), {
        params: this.reportParams(fromDate, toDate, branchId),
      }),
    );
  }

  getPurchasesReport(fromDate?: string, toDate?: string, branchId?: string): Observable<PurchaseReportRowDto[]> {
    return this.unwrap(
      this.http.get<ApiResponse<PurchaseReportRowDto[]>>(this.url('reporting', '/v1/reports/purchases'), {
        params: this.reportParams(fromDate, toDate, branchId),
      }),
    );
  }

  getStockReport(lowStockOnly = false): Observable<StockSnapshotDto[]> {
    return this.unwrap(
      this.http.get<ApiResponse<StockSnapshotDto[]>>(this.url('reporting', '/v1/reports/stock'), {
        params: new HttpParams().set('lowStockOnly', lowStockOnly),
      }),
    );
  }

  getProfitReport(fromDate?: string, toDate?: string, branchId?: string): Observable<ProfitReport> {
    return this.unwrap(
      this.http.get<ApiResponse<ProfitReport>>(this.url('reporting', '/v1/reports/profit'), {
        params: this.reportParams(fromDate, toDate, branchId),
      }),
    );
  }

  getDailyClosingReport(reportDate?: string): Observable<DailyClosingReportDto> {
    let params = new HttpParams();
    if (reportDate) params = params.set('reportDate', reportDate);
    return this.unwrap(
      this.http.get<ApiResponse<DailyClosingReportDto>>(this.url('reporting', '/v1/reports/daily-closing'), { params }),
    );
  }

  exportSalesCsv(fromDate?: string, toDate?: string, branchId?: string): Observable<Blob> {
    return this.http.get(this.url('reporting', '/v1/reports/sales/export'), {
      params: this.reportParams(fromDate, toDate, branchId),
      responseType: 'blob',
    });
  }

  getSalesExportUrl(): string {
    return this.url('reporting', '/v1/reports/sales/export');
  }

  // Notifications
  listNotifications(unreadOnly = false): Observable<PageResponse<NotificationDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<NotificationDto>>>(this.url('notification', '/v1/notifications'), {
        params: new HttpParams().set('unreadOnly', unreadOnly),
      }),
    );
  }

  getUnreadNotificationCount(): Observable<number> {
    return this.unwrap(
      this.http.get<ApiResponse<{ unreadCount: number }>>(this.url('notification', '/v1/notifications/unread-count')),
    ).pipe(map((r) => r.unreadCount));
  }

  markNotificationRead(id: string): Observable<NotificationDto> {
    return this.unwrap(
      this.http.patch<ApiResponse<NotificationDto>>(this.url('notification', `/v1/notifications/${id}/read`), {}),
    );
  }

  markAllNotificationsRead(): Observable<void> {
    return this.unwrap(this.http.post<ApiResponse<unknown>>(this.url('notification', '/v1/notifications/read-all'), {})).pipe(
      map(() => undefined),
    );
  }

  // Business / Branches / Settings
  getCurrentBusiness(): Observable<BusinessDto> {
    return this.unwrap(this.http.get<ApiResponse<BusinessDto>>(this.url('business', '/v1/businesses/current')));
  }

  listBranches(): Observable<BranchDto[]> {
    return this.unwrap(this.http.get<ApiResponse<BranchDto[]>>(this.url('business', '/v1/branches')));
  }

  getBusinessSettings(): Observable<BusinessSettingsDto> {
    return this.unwrap(
      this.http.get<ApiResponse<BusinessSettingsDto>>(this.url('business', '/v1/business-settings')),
    );
  }

  updateBusinessSettings(request: UpdateBusinessSettingsRequest): Observable<BusinessSettingsDto> {
    return this.unwrap(
      this.http.put<ApiResponse<BusinessSettingsDto>>(this.url('business', '/v1/business-settings'), request),
    );
  }

  // Subscription
  getCurrentSubscription(): Observable<SubscriptionDto> {
    return this.unwrap(this.http.get<ApiResponse<SubscriptionDto>>(this.url('subscription', '/v1/subscriptions/current')));
  }

  listPlans(): Observable<PlanDto[]> {
    return this.unwrap(this.http.get<ApiResponse<PlanDto[]>>(this.url('subscription', '/v1/subscriptions/plans')));
  }

  upgradePlan(planCode: string): Observable<SubscriptionDto> {
    return this.unwrap(
      this.http.post<ApiResponse<SubscriptionDto>>(this.url('subscription', '/v1/subscriptions/upgrade'), { planCode }),
    );
  }

  // Users
  listUsers(params?: PageParams): Observable<PageResponse<UserProfileDto>> {
    let httpParams = this.pageParams(params);
    if (params?.q) {
      httpParams = httpParams.set('query', params.q);
    }
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<UserProfileDto>>>(this.url('user', '/v1/users'), {
        params: httpParams,
      }),
    );
  }

  createUser(body: CreateUserInput): Observable<UserProfileDto> {
    return this.unwrap(this.http.post<ApiResponse<UserProfileDto>>(this.url('user', '/v1/users'), body));
  }

  updateUser(id: string, body: UpdateUserInput): Observable<UserProfileDto> {
    return this.unwrap(this.http.put<ApiResponse<UserProfileDto>>(this.url('user', `/v1/users/${id}`), body));
  }

  enableUser(id: string): Observable<UserProfileDto> {
    return this.unwrap(this.http.post<ApiResponse<UserProfileDto>>(this.url('user', `/v1/users/${id}/enable`), {}));
  }

  disableUser(id: string): Observable<UserProfileDto> {
    return this.unwrap(this.http.post<ApiResponse<UserProfileDto>>(this.url('user', `/v1/users/${id}/disable`), {}));
  }

  deleteUser(id: string): Observable<void> {
    return this.http.delete<void>(this.url('user', `/v1/users/${id}`));
  }

  syncKeycloakUsers(): Observable<UserProfileDto[]> {
    return this.unwrap(this.http.post<ApiResponse<UserProfileDto[]>>(this.url('user', '/v1/users/sync-keycloak'), {}));
  }

  // Platform Admin
  adminListBusinesses(params?: PageParams): Observable<PageResponse<BusinessDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<BusinessDto>>>(this.url('business', '/v1/admin/businesses'), {
        params: this.pageParams(params),
      }),
    );
  }

  adminSuspendBusiness(businessId: string): Observable<BusinessDto> {
    return this.unwrap(
      this.http.post<ApiResponse<BusinessDto>>(this.url('business', `/v1/admin/businesses/${businessId}/suspend`), {}),
    );
  }

  adminActivateBusiness(businessId: string): Observable<BusinessDto> {
    return this.unwrap(
      this.http.post<ApiResponse<BusinessDto>>(this.url('business', `/v1/admin/businesses/${businessId}/activate`), {}),
    );
  }

  adminDisableUser(userId: string): Observable<UserProfileDto> {
    return this.unwrap(this.http.post<ApiResponse<UserProfileDto>>(this.url('user', `/v1/users/${userId}/disable`), {}));
  }
}
