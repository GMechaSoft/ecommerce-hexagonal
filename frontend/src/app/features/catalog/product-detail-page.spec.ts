import { Role } from '../../core/auth/auth.models';
import { RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { openCatalogPage, product } from './catalog.page-testing';

describe('ProductDetailPage', () => {
  let t: RoutedPageTest;
  const url = `/api/products/${product().id}`;

  afterEach(() => t.backend.verify());

  async function open(shown = product(), role: Role | null = 'ADMIN'): Promise<void> {
    t = await openCatalogPage(`/products/${shown.id}`, role);
    (await t.request(`/api/products/${shown.id}`)).flush(shown);
    await t.settle();
  }

  function status(): string | undefined {
    return t.page().querySelector('[data-testid="status"]')?.textContent?.trim();
  }

  it('shows the product to anyone, without the administration', async () => {
    await open(product({ description: null }), null);

    expect(t.page().textContent).toContain('Cable USB-C');
    expect(t.page().textContent).toContain('$ 1,250.50');
    expect(t.page().textContent).toContain('Sin descripción.');
    expect(status()).toBeUndefined();
    expect(t.page().textContent).not.toContain('Editar');
    expect(t.button('Volver a los productos').getAttribute('href')).toBe('/products');
  });

  it('links administrators to the edit page', async () => {
    await open();

    expect(status()).toBe('Activo');
    expect(t.button('Editar').getAttribute('href')).toBe(`/products/${product().id}/edit`);
  });

  it('asks before deactivating and deactivates once confirmed', async () => {
    await open();

    t.button('Desactivar').click();
    await t.settle();
    expect(document.querySelector('mat-dialog-container')?.textContent).toContain(
      'dejará de mostrarse y de venderse',
    );
    [...document.querySelectorAll<HTMLElement>('mat-dialog-container button')]
      .find((button) => button.textContent?.includes('Desactivar'))
      ?.click();
    const request = await t.request(url);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ active: false });
    request.flush(product({ active: false }));
    await t.settle();

    expect(status()).toBe('Inactivo');
  });

  it('activates without asking', async () => {
    await open(product({ active: false }));

    t.button('Activar').click();
    const request = await t.request(url);
    expect(request.request.body).toEqual({ active: true });
    request.flush(product());
    await t.settle();

    expect(status()).toBe('Activo');
  });

  it('explains that the product does not exist', async () => {
    t = await openCatalogPage('/products/missing');

    (await t.request('/api/products/missing')).flush(
      { status: 404 },
      { status: 404, statusText: 'Not Found' },
    );
    await t.settle();

    expect(t.page().textContent).toContain('No se encontró el producto.');
  });
});
