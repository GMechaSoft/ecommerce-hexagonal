import { RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { openCatalogPage, product } from './catalog.page-testing';

describe('ProductFormPage', () => {
  let t: RoutedPageTest;

  afterEach(() => t.backend.verify());

  function fillNew(): void {
    t.type('sku', ' usb-c-1m ');
    t.type('name', ' Cable USB-C ');
    t.type('category', 'Accesorios');
    t.type('price', '1250.50');
    t.type('initialStock', '10');
    t.type('description', '   ');
  }

  describe('creating', () => {
    it('is only for administrators', async () => {
      t = await openCatalogPage('/products/new', 'CUSTOMER');

      expect(t.router.url).toBe('/');
    });

    it('sends the product and opens it', async () => {
      t = await openCatalogPage('/products/new', 'ADMIN');
      fillNew();

      t.button('Crear producto').click();
      const request = await t.request('/api/products');
      expect(request.request.body).toEqual({
        sku: 'usb-c-1m',
        name: 'Cable USB-C',
        description: null,
        category: 'Accesorios',
        price: 1250.5,
        initialStock: 10,
      });
      request.flush(product(), { status: 201, statusText: 'Created' });

      (await t.request(`/api/products/${product().id}`)).flush(product());
      await t.settle();
      expect(t.router.url).toBe(`/products/${product().id}`);
    });

    it.each([
      ['price', '12,50', 'Escribe un importe con hasta dos decimales'],
      ['price', '0', 'Debe ser mayor que 0.'],
      ['initialStock', '1.5', 'Escribe un número entero'],
      ['initialStock', '1000001', 'Debe ser como máximo 1000000.'],
      ['sku', 'A', 'Usa de 2 a 40 letras'],
    ])('does not send %s = %j', async (field, value, message) => {
      t = await openCatalogPage('/products/new', 'ADMIN');
      fillNew();
      t.type(field, value);

      t.button('Crear producto').click();
      await t.settle();

      t.backend.expectNone('/api/products');
      expect(t.page().textContent).toContain(message);
    });

    it('shows a SKU already in use next to the field', async () => {
      t = await openCatalogPage('/products/new', 'ADMIN');
      fillNew();

      t.button('Crear producto').click();
      (await t.request('/api/products')).flush(
        { status: 409, detail: 'A product with SKU USB-C-1M already exists' },
        { status: 409, statusText: 'Conflict' },
      );
      await t.settle();

      expect(t.page().textContent).toContain('Ya existe un producto con este SKU.');
    });
  });

  describe('editing', () => {
    const editUrl = `/products/${product().id}/edit`;
    const apiUrl = `/api/products/${product().id}`;

    async function openEdit(): Promise<void> {
      t = await openCatalogPage(editUrl, 'ADMIN');
      (await t.request(apiUrl)).flush(product());
      await t.settle();
    }

    function input(name: string): HTMLInputElement | null {
      return t.page().querySelector<HTMLInputElement>(`input[formcontrolname="${name}"]`);
    }

    it('fills the form and keeps the SKU and the stock out of it', async () => {
      await openEdit();

      expect(input('name')?.value).toBe('Cable USB-C');
      expect(input('price')?.value).toBe('1250.50');
      expect(input('sku')?.disabled).toBe(true);
      expect(input('initialStock')).toBeNull();
    });

    it('saves the changes and goes back to the product', async () => {
      await openEdit();
      t.type('price', '999');
      t.type('description', '');

      t.button('Guardar cambios').click();
      const request = await t.request(apiUrl);
      expect(request.request.method).toBe('PUT');
      expect(request.request.body).toEqual({
        name: 'Cable USB-C',
        description: null,
        category: 'Accesorios',
        price: 999,
      });
      request.flush(product({ price: 999 }));

      (await t.request(apiUrl)).flush(product({ price: 999 }));
      await t.settle();
      expect(t.router.url).toBe(`/products/${product().id}`);
    });
  });
});
