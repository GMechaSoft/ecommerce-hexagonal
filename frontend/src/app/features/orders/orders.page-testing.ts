import { Page } from '../../core/api/page';
import { loginResult } from '../../core/auth/auth.testing';
import { Order, OrderableProduct } from './orders.models';
// Loads the lazy chunk once, when the spec file is imported (see `openRoutedPage`).
import './orders.routes';

/** Test data: an order of the signed-in customer of `loginResult`. */
export function order(overrides: Partial<Order> = {}): Order {
  const customer = loginResult().user;
  return {
    id: '7a3e9c1d-2b4f-4a6e-8c0d-1e2f3a4b5c6d',
    customer: { id: customer.id, email: customer.email, fullName: customer.fullName },
    placedAt: '2026-12-14T15:30:00Z',
    origin: 'MANUAL',
    lines: [
      {
        productId: 'p-1',
        sku: 'USB-C-1M',
        name: 'Cable USB-C',
        quantity: 2,
        unitPrice: 12.5,
        lineTotal: 25,
      },
    ],
    discounts: [{ rule: 'PROMOTION_PERIOD', percentage: 10 }],
    subtotal: 25,
    discountPercentage: 10,
    discountAmount: 2.5,
    total: 22.5,
    ...overrides,
  };
}

export function orderPage(items: Order[], overrides: Partial<Page<Order>> = {}): Page<Order> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

export function orderable(overrides: Partial<OrderableProduct> = {}): OrderableProduct {
  return { id: 'p-1', sku: 'USB-C-1M', name: 'Cable USB-C', price: 12.5, ...overrides };
}

export function productPage(items: OrderableProduct[]): Page<OrderableProduct> {
  return { items, page: 0, size: 10, totalItems: items.length };
}
