import { Role } from '../../core/auth/auth.models';
import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { order } from './orders.page-testing';

describe('OrderDetailPage', () => {
  let t: RoutedPageTest;

  afterEach(() => t.backend.verify());

  async function open(role: Role, shown = order()): Promise<void> {
    t = await openRoutedPage(`/orders/${shown.id}`, role);
    (await t.request(`/api/orders/${shown.id}`)).flush(shown);
    await t.settle();
  }

  /** The texts of the cells or terms inside `selector`, joined by « | ». */
  function text(selector: string): string {
    const cells = t.page().querySelector(selector)?.querySelectorAll('td, dt, dd') ?? [];
    return [...cells].map((cell) => cell.textContent?.replace(/\s+/g, ' ').trim()).join(' | ');
  }

  it('shows the lines as they were bought and the discounts', async () => {
    await open('CUSTOMER');

    expect(text('tr.mat-mdc-row')).toBe('Cable USB-C | USB-C-1M | 2 | $ 12.50 | $ 25.00');
    expect(text('[data-testid="totals"]')).toBe(
      'Subtotal | $ 25.00 | Temporada de descuentos | 10 % | Descuento (10 %) | −$ 2.50 | Total | $ 22.50',
    );
    expect(t.page().querySelector('[data-testid="customer"]')).toBeNull();
  });

  it('shows administrators who placed the order', async () => {
    await open('ADMIN');

    expect(t.page().querySelector('[data-testid="customer"]')?.textContent?.trim()).toBe(
      'Ana Pérez (ana@example.com)',
    );
  });

  it('leaves out the discount lines when there are none', async () => {
    await open('CUSTOMER', order({ discounts: [], discountPercentage: 0, discountAmount: 0 }));

    expect(text('[data-testid="totals"]')).toBe('Subtotal | $ 25.00 | Total | $ 22.50');
  });

  it('explains that the order does not exist', async () => {
    t = await openRoutedPage('/orders/missing', 'CUSTOMER');

    (await t.request('/api/orders/missing')).flush(
      { status: 404 },
      { status: 404, statusText: 'Not Found' },
    );
    await t.settle();

    expect(t.page().textContent).toContain('No se encontró la orden.');
  });
});
