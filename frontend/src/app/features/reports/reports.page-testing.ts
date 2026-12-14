import { Page } from '../../core/api/page';
import { ActiveProductRow, TopCustomerRow, TopSellingProductRow } from './reports.models';
// Loads the lazy chunk once, when the spec file is imported (see `openRoutedPage`).
import './reports.routes';

export function activeProduct(overrides: Partial<ActiveProductRow> = {}): ActiveProductRow {
  return {
    productId: 'p-1',
    sku: 'USB-C-1M',
    name: 'Cable USB-C',
    category: 'Accesorios',
    price: 12.5,
    stock: 1200,
    ...overrides,
  };
}

export function activeProductPage(
  items: ActiveProductRow[],
  overrides: Partial<Page<ActiveProductRow>> = {},
): Page<ActiveProductRow> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

export function topProduct(overrides: Partial<TopSellingProductRow> = {}): TopSellingProductRow {
  return {
    rank: 1,
    productId: 'p-1',
    sku: 'USB-C-1M',
    name: 'Cable USB-C',
    active: true,
    unitsSold: 1500,
    orders: 12,
    revenue: 18750,
    ...overrides,
  };
}

export function topCustomer(overrides: Partial<TopCustomerRow> = {}): TopCustomerRow {
  return {
    rank: 1,
    customerId: 'u-1',
    email: 'ana@example.com',
    fullName: 'Ana Pérez',
    orders: 7,
    totalSpent: 1160.82,
    ...overrides,
  };
}
