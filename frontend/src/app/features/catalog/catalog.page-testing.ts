import { Page } from '../../core/api/page';
import { Role } from '../../core/auth/auth.models';
import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { Product } from './catalog.models';
// Loads the lazy chunk once, when the spec file is imported (see `openRoutedPage`).
import './catalog.routes';

export function product(overrides: Partial<Product> = {}): Product {
  return {
    id: '5d1f8a2c-3b4e-4c6d-8e9f-0a1b2c3d4e5f',
    sku: 'USB-C-1M',
    name: 'Cable USB-C',
    description: 'Un metro, trenzado.',
    category: 'Accesorios',
    price: 1250.5,
    active: true,
    createdAt: '2026-12-10T09:30:00Z',
    ...overrides,
  };
}

export function productPage(
  items: Product[],
  overrides: Partial<Page<Product>> = {},
): Page<Product> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

/** The search the list page sends for the default filters, plus `extra` query parameters. */
export function searchUrl(extra = '', status = 'ACTIVE', sort = 'NAME'): string {
  return `/api/products?status=${status}&sort=${sort}&page=0&size=20${extra}`;
}

/** Opens a catalog page anonymously, or signed in as `role`. */
export function openCatalogPage(url: string, role: Role | null = null): Promise<RoutedPageTest> {
  return openRoutedPage(url, role);
}
