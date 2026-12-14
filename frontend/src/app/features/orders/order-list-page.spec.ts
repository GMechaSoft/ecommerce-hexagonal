import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { order, orderPage } from './orders.page-testing';

describe('OrderListPage', () => {
  let t: RoutedPageTest;
  const listUrl = '/api/orders?page=0&size=20';

  afterEach(() => t.backend.verify());

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map((cell) => cell.textContent?.trim()).join(' | '),
    );
  }

  async function confirmDialog(): Promise<void> {
    await t.settle();
    [...document.querySelectorAll<HTMLElement>('mat-dialog-container button')]
      .find((button) => button.textContent?.includes('Comprar'))
      ?.click();
  }

  it('shows customers their orders and how to place new ones', async () => {
    t = await openRoutedPage('/orders', 'CUSTOMER');

    (await t.request(listUrl)).flush(orderPage([order()]));
    await t.settle();

    expect(t.page().querySelector('h1')?.textContent).toBe('Mis órdenes');
    expect(rows()).toEqual([
      expect.stringMatching(/^14\/12\/2026 \d\d:30 \| Manual \| 1 \| 10 % \| \$ 22\.50$/),
    ]);
    expect(t.button('Nueva orden').getAttribute('href')).toBe('/orders/new');
  });

  it('shows administrators who placed each order, without the buttons to buy', async () => {
    t = await openRoutedPage('/orders', 'ADMIN');

    (await t.request(listUrl)).flush(orderPage([order()]));
    await t.settle();

    expect(rows()[0]).toContain('ana@example.com');
    expect(t.page().textContent).not.toContain('Nueva orden');
  });

  it('asks the anonymous user to sign in', async () => {
    t = await openRoutedPage('/orders', null);

    expect(t.router.url).toBe('/login?returnUrl=%2Forders');
  });

  it('places a random order once confirmed and opens it', async () => {
    t = await openRoutedPage('/orders', 'CUSTOMER');
    (await t.request(listUrl)).flush(orderPage([]));
    await t.settle();

    t.button('Orden aleatoria').click();
    await confirmDialog();
    (await t.request('/api/orders/random')).flush(order({ id: 'o-9', origin: 'RANDOM' }), {
      status: 201,
      statusText: 'Created',
    });

    (await t.request('/api/orders/o-9')).flush(order({ id: 'o-9', origin: 'RANDOM' }));
    await t.settle();
    expect(t.router.url).toBe('/orders/o-9');
  });

  it('explains that there is nothing to buy at random', async () => {
    t = await openRoutedPage('/orders', 'CUSTOMER');
    (await t.request(listUrl)).flush(orderPage([]));
    await t.settle();

    t.button('Orden aleatoria').click();
    await confirmDialog();
    (await t.request('/api/orders/random')).flush(
      { status: 422 },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await t.settle();

    expect(t.page().textContent).toContain(
      'No hay productos disponibles para una orden aleatoria.',
    );
  });
});
