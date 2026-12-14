import { Page } from '../../core/api/page';
import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { StockItem } from './inventory.models';
// Loads the lazy chunk once, when the spec file is imported (see `openRoutedPage`).
import './inventory.routes';

export function stockItem(overrides: Partial<StockItem> = {}): StockItem {
  return {
    productId: '5d1f8a2c-3b4e-4c6d-8e9f-0a1b2c3d4e5f',
    sku: 'USB-C-1M',
    name: 'Cable USB-C',
    active: true,
    stock: 12,
    ...overrides,
  };
}

export function stockPage(
  items: StockItem[],
  overrides: Partial<Page<StockItem>> = {},
): Page<StockItem> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

/** Opens the inventory as an administrator, after answering its first request with `items`. */
export async function openInventory(items: StockItem[]): Promise<RoutedPageTest> {
  const t = await openRoutedPage('/inventory', 'ADMIN');
  (await t.request('/api/inventory?page=0&size=20')).flush(stockPage(items));
  await t.settle();
  return t;
}
