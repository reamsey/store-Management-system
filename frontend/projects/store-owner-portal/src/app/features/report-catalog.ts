export type ReportKey =
  | 'daily-sales'
  | 'weekly-sales'
  | 'monthly-sales'
  | 'annual-sales'
  | 'by-product'
  | 'by-category'
  | 'by-cashier'
  | 'by-branch'
  | 'by-payment-method'
  | 'by-customer'
  | 'discounts'
  | 'refunds'
  | 'cancelled'
  | 'profit-loss'
  | 'daily-closing'
  | 'purchases'
  | 'stock-valuation';

export type ReportGroupId = 'TIME' | 'BREAKDOWN' | 'EXCEPTIONS' | 'FINANCIAL';

export interface ReportDefinition {
  key: ReportKey;
  group: ReportGroupId;
  title: string;
  description: string;
}

export interface ReportGroup {
  id: ReportGroupId;
  title: string;
  description: string;
  items: ReportDefinition[];
}

export const REPORT_DEFINITIONS: ReportDefinition[] = [
  {
    key: 'daily-sales',
    group: 'TIME',
    title: 'Daily Sales',
    description: 'Day-by-day orders, items sold, subtotal, discounts, tax, cash, non-cash, and net sales.',
  },
  {
    key: 'weekly-sales',
    group: 'TIME',
    title: 'Weekly Sales',
    description: 'ISO week-by-week sales totals and payment mix breakdown.',
  },
  {
    key: 'monthly-sales',
    group: 'TIME',
    title: 'Monthly Sales',
    description: 'Month-by-month revenue, discounts, taxes, and order counts.',
  },
  {
    key: 'annual-sales',
    group: 'TIME',
    title: 'Annual Sales',
    description: 'Year-by-year sales performance summary.',
  },
  {
    key: 'by-product',
    group: 'BREAKDOWN',
    title: 'Sales by Product',
    description: 'Top-selling products with image, SKU, category, unit, invoices, quantity, and revenue.',
  },
  {
    key: 'by-category',
    group: 'BREAKDOWN',
    title: 'Sales by Category',
    description: 'Product count, invoice count, quantity sold, revenue share %, and total by category.',
  },
  {
    key: 'by-cashier',
    group: 'BREAKDOWN',
    title: 'Sales by Cashier',
    description: 'Orders, items, cash, non-cash, and total sales handled by each cashier.',
  },
  {
    key: 'by-branch',
    group: 'BREAKDOWN',
    title: 'Sales by Branch',
    description: 'Compare orders, items, discounts, and net sales across store branches.',
  },
  {
    key: 'by-payment-method',
    group: 'BREAKDOWN',
    title: 'Sales by Payment Method',
    description: 'Orders, items, share %, and revenue grouped by Cash, Card, QR, and other methods.',
  },
  {
    key: 'by-customer',
    group: 'BREAKDOWN',
    title: 'Sales by Customer',
    description: 'Customer purchase totals, orders, discounts, and walk-in customer summary.',
  },
  {
    key: 'discounts',
    group: 'EXCEPTIONS',
    title: 'Discount Reports',
    description: 'Discounted invoices showing line discounts, order discounts, and final totals.',
  },
  {
    key: 'refunds',
    group: 'EXCEPTIONS',
    title: 'Refund Reports',
    description: 'Returned and refunded transactions with return #, invoice #, date/time, reason, and total.',
  },
  {
    key: 'cancelled',
    group: 'EXCEPTIONS',
    title: 'Cancelled Transaction Reports',
    description: 'All cancelled orders with invoice #, date/time, cashier, method, and amount.',
  },
  {
    key: 'profit-loss',
    group: 'FINANCIAL',
    title: 'Profit & Loss (P&L)',
    description: 'Gross revenue, COGS, gross profit, margin %, and total purchase cost.',
  },
  {
    key: 'daily-closing',
    group: 'FINANCIAL',
    title: 'Daily Closing Summary',
    description: 'End-of-day sales, gross profit, and payment method collection/refund summary.',
  },
  {
    key: 'purchases',
    group: 'FINANCIAL',
    title: 'Purchase Cost Report',
    description: 'Goods receipts and total purchase costs by date and branch.',
  },
  {
    key: 'stock-valuation',
    group: 'FINANCIAL',
    title: 'Stock Valuation Report',
    description: 'Current on-hand, available, unit cost, stock value, and low-stock alerts.',
  },
];

export const REPORT_GROUPS: ReportGroup[] = [
  {
    id: 'TIME',
    title: 'Time-Based Sales Reports',
    description: 'Open each period summary on its own dedicated page.',
    items: REPORT_DEFINITIONS.filter((r) => r.group === 'TIME'),
  },
  {
    id: 'BREAKDOWN',
    title: 'Sales Breakdown Reports',
    description: 'Analyze sales one dimension at a time.',
    items: REPORT_DEFINITIONS.filter((r) => r.group === 'BREAKDOWN'),
  },
  {
    id: 'EXCEPTIONS',
    title: 'Discounts, Refunds & Cancelled',
    description: 'Review exceptions, discounts, refunds, and voided sales separately.',
    items: REPORT_DEFINITIONS.filter((r) => r.group === 'EXCEPTIONS'),
  },
  {
    id: 'FINANCIAL',
    title: 'Financial & Inventory Reports',
    description: 'P&L, end-of-day closing, purchase costs, and stock valuation.',
    items: REPORT_DEFINITIONS.filter((r) => r.group === 'FINANCIAL'),
  },
];

export function findReport(key: string | null | undefined): ReportDefinition | undefined {
  return REPORT_DEFINITIONS.find((r) => r.key === key);
}
