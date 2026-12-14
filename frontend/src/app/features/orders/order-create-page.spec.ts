import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { order, orderable, productPage } from './orders.page-testing';

describe('OrderCreatePage', () => {
  let t: RoutedPageTest;

  afterEach(() => t.backend.verify());

  const cable = orderable();
  const mouse = orderable({ id: 'p-2', sku: 'MOU-1', name: 'Mouse', price: 0.1 });

  async function searchAndShow(text: string, found = [cable, mouse]): Promise<void> {
    t.type('text', text);
    t.button('Buscar').click();
    (await t.request(`/api/products?q=${text}&size=10`)).flush(productPage(found));
    await t.settle();
  }

  function quantityInputs(): HTMLInputElement[] {
    return [...t.page().querySelectorAll<HTMLInputElement>('input[formcontrolname="quantity"]')];
  }

  function subtotal(): string | undefined {
    return t.page().querySelector('[data-testid="subtotal"]')?.textContent?.trim();
  }

  it('is only for customers', async () => {
    t = await openRoutedPage('/orders/new', 'ADMIN');

    expect(t.router.url).toBe('/');
  });

  it('adds products, adds up the lines and places the order', async () => {
    t = await openRoutedPage('/orders/new', 'CUSTOMER');
    await searchAndShow('a');

    t.button('Añadir Cable USB-C').click();
    t.button('Añadir Mouse').click();
    t.button('Añadir Mouse').click();
    await t.settle();
    const [, mouseQuantity] = quantityInputs();
    mouseQuantity.value = '3';
    mouseQuantity.dispatchEvent(new Event('input'));
    await t.settle();

    // 12.50 + 3 × 0.10, without floating point drift.
    expect(subtotal()).toBe('$ 12.80');
    t.button('Confirmar orden').click();
    const request = await t.request('/api/orders');
    expect(request.request.body).toEqual({
      lines: [
        { productId: 'p-1', quantity: 1 },
        { productId: 'p-2', quantity: 3 },
      ],
    });
    request.flush(order({ id: 'o-1' }), { status: 201, statusText: 'Created' });

    (await t.request('/api/orders/o-1')).flush(order({ id: 'o-1' }));
    await t.settle();
    expect(t.router.url).toBe('/orders/o-1');
  });

  it('adds one more unit when a product is added again', async () => {
    t = await openRoutedPage('/orders/new', 'CUSTOMER');
    await searchAndShow('cable', [cable]);

    t.button('Añadir Cable USB-C').click();
    t.button('Añadir Cable USB-C').click();
    await t.settle();

    expect(quantityInputs().map((input) => input.value)).toEqual(['2']);
  });

  it('does not place an order with an invalid quantity', async () => {
    t = await openRoutedPage('/orders/new', 'CUSTOMER');
    await searchAndShow('cable', [cable]);
    t.button('Añadir Cable USB-C').click();
    await t.settle();
    t.type('quantity', '1001');
    await t.settle();

    t.button('Confirmar orden').click();
    await t.settle();

    t.backend.expectNone('/api/orders');
    expect(t.page().textContent).toContain('Debe ser como máximo 1000.');
    expect(subtotal()).toBe('—');
  });

  it('removes a product from the order', async () => {
    t = await openRoutedPage('/orders/new', 'CUSTOMER');
    await searchAndShow('cable', [cable]);
    t.button('Añadir Cable USB-C').click();
    await t.settle();

    t.button('Quitar Cable USB-C').click();
    await t.settle();

    expect(quantityInputs()).toHaveLength(0);
    expect(t.button('Confirmar orden').hasAttribute('disabled')).toBe(true);
  });

  it('explains a product that is no longer available', async () => {
    t = await openRoutedPage('/orders/new', 'CUSTOMER');
    await searchAndShow('cable', [cable]);
    t.button('Añadir Cable USB-C').click();
    await t.settle();

    t.button('Confirmar orden').click();
    (await t.request('/api/orders')).flush(
      { status: 422 },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await t.settle();

    expect(t.page().textContent).toContain('no tiene stock suficiente');
    expect(t.router.url).toBe('/orders/new');
  });
});
