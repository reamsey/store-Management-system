import { InjectionToken } from '@angular/core';

export const API_GATEWAY_URL = new InjectionToken<string>('API_GATEWAY_URL', {
  providedIn: 'root',
  factory: () => 'http://localhost:8080',
});

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  timestamp: string;
  correlationId?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PageParams {
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: 'ASC' | 'DESC';
  q?: string;
  categoryId?: string;
  branchId?: string;
  shiftId?: string;
  productId?: string;
  invoiceNumber?: string;
  status?: string;
  mineOnly?: boolean;
}

export interface DashboardSummary {
  fromDate: string;
  toDate: string;
  totalSalesCount: number;
  grossRevenue: number;
  cogsTotal: number;
  grossProfit: number;
  totalPurchaseCost: number;
  lowStockItemCount: number;
  totalStockValuation: number;
  topProducts: Array<{
    productId: string;
    qtySold: number;
    revenueTotal: number;
    cogsTotal: number;
    grossProfit: number;
  }>;
}

export interface ProfitReport {
  fromDate: string;
  toDate: string;
  grossRevenue: number;
  discountTotal: number;
  taxTotal: number;
  cogsTotal: number;
  grossProfit: number;
  grossMarginPercent: number;
  totalPurchaseCost: number;
}

export interface SalesReportRowDto {
  id: string;
  reportDate: string;
  branchId: string;
  cashierId: string;
  currency: string;
  saleCount: number;
  grossRevenue: number;
  discountTotal: number;
  taxTotal: number;
  cogsTotal: number;
  grossProfit: number;
}

export interface PurchaseReportRowDto {
  id: string;
  reportDate: string;
  branchId: string;
  receiptCount: number;
  totalCost: number;
}

export interface StockSnapshotDto {
  id: string;
  locationId: string;
  productId: string;
  variantId?: string;
  onHand: number;
  available: number;
  unitCost: number;
  stockValue: number;
  lowStock: boolean;
}

export interface DailyClosingPaymentDto {
  paymentMethod: string;
  currency: string;
  collectedTotal: number;
  refundedTotal: number;
  netTotal: number;
}

export interface DailyClosingReportDto {
  reportDate: string;
  saleCount: number;
  grossRevenue: number;
  cogsTotal: number;
  grossProfit: number;
  paymentBreakdown: DailyClosingPaymentDto[];
}

export interface ProductDto {
  id: string;
  variantId?: string;
  priceId?: string;
  barcodeId?: string;
  sku: string;
  name: string;
  nameKm?: string;
  barcode?: string;
  categoryId?: string;
  brandId?: string;
  unitId?: string;
  costPrice: number;
  sellingPrice: number;
  currency: 'USD' | 'KHR';
  reorderLevel?: number;
  active: boolean;
  imageMediaId?: string;
}

export interface RawBackendProduct {
  id: string;
  name: string;
  categoryId?: string;
  brandId?: string;
  unitId?: string;
  primaryImageMediaId?: string;
  active: boolean;
  sku?: string;
  barcode?: string;
  costPrice?: number;
  sellingPrice?: number;
  currency?: 'USD' | 'KHR';
  variants?: Array<{
    id: string;
    sku: string;
    name: string;
    imageMediaId?: string;
    barcodes?: Array<{ id?: string; code: string; primaryBarcode?: boolean }>;
    prices?: Array<{ id?: string; sellingPrice: number; costPrice: number; currency: 'USD' | 'KHR'; active?: boolean }>;
  }>;
}

export interface CreateCatalogProductInput {
  name: string;
  sku: string;
  categoryId: string;
  unitId?: string;
  barcode?: string;
  costPrice: number;
  sellingPrice: number;
  currency?: 'USD' | 'KHR';
  primaryImageMediaId?: string;
}

export interface UpdateCatalogProductInput {
  id: string;
  name: string;
  categoryId: string;
  unitId?: string;
  variantId?: string;
  sku: string;
  barcodeId?: string;
  barcode?: string;
  priceId?: string;
  costPrice: number;
  sellingPrice: number;
  currency?: 'USD' | 'KHR';
  primaryImageMediaId?: string;
}

export interface CategoryDto {
  id: string;
  code?: string;
  slug?: string;
  name: string;
  description?: string;
  active?: boolean;
}

export interface BrandDto {
  id: string;
  code: string;
  name: string;
}

export interface UnitDto {
  id: string;
  code: string;
  nameEn: string;
  nameKm: string;
  baseUnitCode?: string;
  conversionToBase: number;
  active: boolean;
}

export interface SupplierDto {
  id: string;
  code: string;
  name: string;
  phone?: string;
  email?: string;
  address?: string;
  status: string;
}

export interface CustomerDto {
  id: string;
  code: string;
  name: string;
  phone?: string;
  email?: string;
  creditLimit?: number;
  status: string;
}

export interface PurchaseOrderDto {
  id: string;
  orderNumber: string;
  supplierId: string;
  branchId: string;
  status: string;
  totalAmount: number;
  currency: string;
  approvedAt?: string;
  createdAt: string;
  updatedAt?: string;
  lines: Array<{
    id?: string;
    productId: string;
    qtyOrdered: number;
    qtyReceived?: number;
    unitCost: number;
  }>;
}

export interface StockBalanceDto {
  id: string;
  locationId: string;
  productId: string;
  variantId?: string;
  onHand: number;
  reserved: number;
  available: number;
  reorderLevel?: number;
  updatedAt?: string;
}

export interface StockMovementDto {
  id: string;
  locationId: string;
  productId: string;
  movementType: string;
  referenceType: string;
  referenceId?: string;
  qty: number;
  unitCost: number;
  createdAt: string;
}

export interface CashierShiftDto {
  id: string;
  branchId: string;
  cashierUserId: string;
  status: 'OPEN' | 'CLOSED';
  openingCash: number;
  openingCashUsd?: number;
  openingCashKhr?: number;
  expectedCash: number;
  countedCash?: number;
  variance?: number;
  varianceAmount?: number;
  currency: string;
  openedAt: string;
  closedAt?: string;
}

export interface SaleOrderDto {
  id: string;
  saleNumber: string;
  receiptNumber?: string;
  shiftId?: string;
  branchId: string;
  cashierUserId?: string;
  customerId?: string;
  status: string;
  paymentMethod: string;
  currency: 'USD' | 'KHR';
  subtotalAmount: number;
  discountTotal?: number;
  lineDiscountTotal?: number;
  orderDiscountAmount?: number;
  taxAmount: number;
  totalAmount: number;
  completedAt?: string;
  createdAt: string;
  lines: Array<{
    productId: string;
    productName?: string;
    qty: number;
    unitPrice: number;
    lineDiscount?: number;
    lineTotal: number;
  }>;
}

export interface SalesReturnDto {
  id: string;
  businessId: string;
  returnNumber: string;
  saleOrderId: string;
  branchId: string;
  locationId?: string;
  reason?: string;
  refundTotal: number;
  currency: 'USD' | 'KHR';
  status: string;
  confirmedAt: string;
  lines: Array<{
    id: string;
    productId: string;
    variantId?: string;
    qtyReturned: number;
    unitPrice: number;
    unitCost: number;
    lineTotal: number;
  }>;
}

export interface PaymentDto {
  id: string;
  paymentNumber: string;
  method: 'CASH' | 'KHQR' | 'BANK_TRANSFER';
  status: string;
  direction: string;
  referenceId: string;
  amount: number;
  currency: string;
  qrPayload?: string;
  externalReference?: string;
  completedAt?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface BusinessDto {
  id: string;
  businessId?: string;
  name: string;
  taxId?: string;
  defaultCurrency: string;
  status: string;
  createdAt?: string;
}

export interface BranchDto {
  id: string;
  code: string;
  name: string;
  address?: string;
  phone?: string;
  status: string;
}

export interface PlanDto {
  id: string;
  code: string;
  name: string;
  monthlyPrice: number;
  yearlyPrice: number;
  currency: string;
  active: boolean;
}

export interface SubscriptionDto {
  id: string;
  planCode: string;
  status: string;
  trialEndsAt?: string;
  currentPeriodStart?: string;
  currentPeriodEnd?: string;
}

export interface UserProfileDto {
  id: string;
  keycloakUserId?: string;
  username: string;
  email: string;
  name: string;
  fullName?: string;
  phone?: string;
  platformAdmin?: boolean;
  status: string;
  roleCode?: string;
}

export interface CreateUserInput {
  username: string;
  name: string;
  email: string;
  phone?: string;
  temporaryPassword?: string;
  roleCode?: string;
}

export interface UpdateUserInput {
  name: string;
  phone?: string;
  roleCode?: string;
}

export interface RoleDto {
  id: string;
  code: string;
  name: string;
  description?: string;
  systemRole?: boolean;
  active?: boolean;
  permissionCodes: string[];
  permissions?: string[];
}

export interface RoleAssignmentDto {
  id: string;
  userId: string;
  roleId: string;
  roleCode: string;
  roleName: string;
  active: boolean;
}

export interface NotificationDto {
  id: string;
  recipientRole?: string;
  eventType: string;
  title: string;
  message: string;
  severity: 'INFO' | 'WARNING' | 'CRITICAL';
  readFlag: boolean;
  createdAt: string;
}

export interface BusinessSettingsDto {
  id: string;
  businessId: string;
  receiptFooter?: string;
  taxRate: number;
  lowStockDefaultThreshold: number;
  allowNegativeStock: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface UpdateBusinessSettingsRequest {
  receiptFooter?: string;
  taxRate: number;
  lowStockDefaultThreshold: number;
  allowNegativeStock: boolean;
}
