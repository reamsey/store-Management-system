import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  API_GATEWAY_URL,
  ApiResponse,
  BranchDto,
  BrandDto,
  BusinessDto,
  CashierShiftDto,
  CategoryDto,
  CustomerDto,
  DashboardSummary,
  NotificationDto,
  PageParams,
  PageResponse,
  PaymentDto,
  PlanDto,
  ProductDto,
  ProfitReport,
  PurchaseOrderDto,
  RoleDto,
  SaleOrderDto,
  StockBalanceDto,
  StockMovementDto,
  SubscriptionDto,
  SupplierDto,
  UserProfileDto,
} from './models';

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
    return this.unwrap(this.http.get<ApiResponse<RoleDto[]>>(this.url('access-control', '/v1/access-control/roles')));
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
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<ProductDto>>>(this.url('product-service', '/v1/products'), {
        params: this.pageParams(params),
      }),
    );
  }

  createProduct(body: Partial<ProductDto>): Observable<ProductDto> {
    return this.unwrap(this.http.post<ApiResponse<ProductDto>>(this.url('product-service', '/v1/products'), body));
  }

  lookupByBarcode(barcode: string): Observable<ProductDto> {
    return this.unwrap(
      this.http.get<ApiResponse<ProductDto>>(this.url('product-service', '/v1/barcodes/lookup'), {
        params: new HttpParams().set('code', barcode),
      }),
    );
  }

  listCategories(): Observable<PageResponse<CategoryDto>> {
    return this.unwrap(this.http.get<ApiResponse<PageResponse<CategoryDto>>>(this.url('product-service', '/v1/categories')));
  }

  listBrands(): Observable<PageResponse<BrandDto>> {
    return this.unwrap(this.http.get<ApiResponse<PageResponse<BrandDto>>>(this.url('product-service', '/v1/brands')));
  }

  // Media
  uploadMedia(ownerType: string, ownerId: string, file: File): Observable<{ id: string; downloadUrl?: string }> {
    const formData = new FormData();
    formData.append('ownerType', ownerType);
    formData.append('ownerId', ownerId);
    formData.append('file', file);
    return this.unwrap(
      this.http.post<ApiResponse<{ id: string; downloadUrl?: string }>>(this.url('media', '/v1/media/upload'), formData),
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

  // Sales & POS
  getCurrentShift(): Observable<CashierShiftDto | null> {
    return this.unwrap(this.http.get<ApiResponse<PageResponse<CashierShiftDto>>>(this.url('sales', '/v1/sales/shifts'))).pipe(
      map((page) => page.content.find((s) => s.status === 'OPEN') ?? null),
    );
  }

  openShift(branchId: string, openingCash: number, currency: 'USD' | 'KHR'): Observable<CashierShiftDto> {
    return this.unwrap(
      this.http.post<ApiResponse<CashierShiftDto>>(this.url('sales', '/v1/sales/shifts/open'), {
        branchId,
        openingCash,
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

  listSaleOrders(params?: PageParams): Observable<PageResponse<SaleOrderDto>> {
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<SaleOrderDto>>>(this.url('sales', '/v1/sales/orders'), {
        params: this.pageParams(params),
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
  getDashboard(fromDate?: string, toDate?: string): Observable<DashboardSummary> {
    let params = new HttpParams();
    if (fromDate) params = params.set('fromDate', fromDate);
    if (toDate) params = params.set('toDate', toDate);
    return this.unwrap(this.http.get<ApiResponse<DashboardSummary>>(this.url('reporting', '/v1/reports/dashboard'), { params }));
  }

  getProfitReport(): Observable<ProfitReport> {
    return this.unwrap(this.http.get<ApiResponse<ProfitReport>>(this.url('reporting', '/v1/reports/profit')));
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
    return this.unwrap(
      this.http.get<ApiResponse<PageResponse<UserProfileDto>>>(this.url('user', '/v1/users'), {
        params: this.pageParams(params),
      }),
    );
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
