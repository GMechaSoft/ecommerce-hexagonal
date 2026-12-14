import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { activeProduct, activeProductPage, topCustomer, topProduct } from './reports.page-testing';

describe('Reports', () => {
  let t: RoutedPageTest;

  afterEach(() => t.backend.verify());

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map((cell) => cell.textContent?.trim()).join(' | '),
    );
  }

  function activeTab(): string | undefined {
    return t.page().querySelector('a.mdc-tab--active')?.textContent?.trim();
  }

  it('opens on the active products, with the page in the address bar', async () => {
    t = await openRoutedPage('/reports', 'ADMIN');

    (await t.request('/api/reports/active-products?page=0&size=20')).flush(
      activeProductPage([activeProduct(), activeProduct({ productId: 'p-2', stock: 0 })], {
        totalItems: 25,
      }),
    );
    await t.settle();

    expect(t.router.url).toBe('/reports/active-products');
    expect(activeTab()).toBe('Productos activos');
    expect(rows()).toEqual([
      'Cable USB-C | USB-C-1M | Accesorios | $ 12.50 | 1,200',
      'Cable USB-C | USB-C-1M | Accesorios | $ 12.50 | Sin stock',
    ]);

    t.page().querySelector<HTMLElement>('.mat-mdc-paginator-navigation-next')?.click();
    (await t.request('/api/reports/active-products?page=1&size=20')).flush(
      activeProductPage([], { page: 1, totalItems: 25 }),
    );
    await t.settle();
    expect(t.router.url).toBe('/reports/active-products?page=1&size=20');
  });

  it('shows the best-selling products and marks the inactive ones', async () => {
    t = await openRoutedPage('/reports/top-products', 'ADMIN');

    (await t.request('/api/reports/top-selling-products')).flush([
      topProduct(),
      topProduct({ rank: 2, productId: 'p-2', name: 'Mouse', sku: 'MOU-1', active: false }),
    ]);
    await t.settle();

    expect(activeTab()).toBe('Más vendidos');
    expect(rows()).toEqual([
      '1 | Cable USB-C | USB-C-1M | 1,500 | 12 | $ 18,750.00',
      '2 | Mouse\u00a0(inactivo) | MOU-1 | 1,500 | 12 | $ 18,750.00',
    ]);
  });

  it('says when there are no sales yet', async () => {
    t = await openRoutedPage('/reports/top-products', 'ADMIN');

    (await t.request('/api/reports/top-selling-products')).flush([]);
    await t.settle();

    expect(rows()).toEqual(['Todavía no hay ventas.']);
  });

  it('shows the most frequent customers with a link to each account', async () => {
    t = await openRoutedPage('/reports/top-customers', 'ADMIN');

    (await t.request('/api/reports/top-customers')).flush([topCustomer()]);
    await t.settle();

    expect(rows()).toEqual(['1 | Ana Pérez | ana@example.com | 7 | $ 1,160.82']);
    expect(t.page().querySelector('td a')?.getAttribute('href')).toBe('/users/u-1');
  });

  it('offers to retry when a report fails', async () => {
    t = await openRoutedPage('/reports/top-customers', 'ADMIN');

    (await t.request('/api/reports/top-customers')).flush(
      { status: 500 },
      { status: 500, statusText: 'Server Error' },
    );
    await t.settle();
    t.button('Reintentar').click();
    (await t.request('/api/reports/top-customers')).flush([]);
    await t.settle();

    expect(rows()).toEqual(['Todavía no hay órdenes.']);
  });

  it('is only for administrators', async () => {
    t = await openRoutedPage('/reports', 'CUSTOMER');

    expect(t.router.url).toBe('/');
  });
});
