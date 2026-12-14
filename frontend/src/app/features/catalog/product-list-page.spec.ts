import { RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { openCatalogPage, product, productPage, searchUrl } from './catalog.page-testing';

describe('ProductListPage', () => {
  let t: RoutedPageTest;

  afterEach(() => t.backend.verify());

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map((cell) => cell.textContent?.trim()).join(' | '),
    );
  }

  function input(name: string): HTMLInputElement | null {
    return t.page().querySelector<HTMLInputElement>(`input[formcontrolname="${name}"]`);
  }

  it('lets anyone search active products, without the administration', async () => {
    t = await openCatalogPage('/products');

    (await t.request(searchUrl())).flush(productPage([product()]));
    await t.settle();

    expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Accesorios | $ 1,250.50']);
    expect(t.page().querySelector('mat-select[formcontrolname="status"]')).toBeNull();
    expect(t.page().textContent).not.toContain('Nuevo producto');
  });

  it('shows administrators the status and the button to create', async () => {
    t = await openCatalogPage('/products?status=ANY', 'ADMIN');

    (await t.request(searchUrl('', 'ANY'))).flush(productPage([product({ active: false })]));
    await t.settle();

    expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Accesorios | $ 1,250.50 | Inactivo']);
    expect(t.button('Nuevo producto').getAttribute('href')).toBe('/products/new');
  });

  it('fills the filters from the address and searches with them', async () => {
    t = await openCatalogPage('/products?q=cable&minPrice=10&sort=PRICE_DESC&page=2');

    (
      await t.request(
        searchUrl('&q=cable&minPrice=10', 'ACTIVE', 'PRICE_DESC').replace('page=0', 'page=2'),
      )
    ).flush(productPage([], { page: 2 }));
    await t.settle();

    expect(input('text')?.value).toBe('cable');
    expect(input('minPrice')?.value).toBe('10');
    expect(t.page().textContent).toContain('No hay productos que coincidan con la búsqueda.');
  });

  it('puts the filters in the address and goes back to the first page', async () => {
    t = await openCatalogPage('/products?page=3');
    (await t.request(searchUrl().replace('page=0', 'page=3'))).flush(productPage([]));
    await t.settle();

    t.type('text', ' cable ');
    t.type('category', 'Accesorios');
    t.type('maxPrice', '99.90');
    t.button('Buscar').click();

    (await t.request(searchUrl('&q=cable&category=Accesorios&maxPrice=99.90'))).flush(
      productPage([product()]),
    );
    await t.settle();
    expect(t.router.url).toBe('/products?q=cable&category=Accesorios&maxPrice=99.90');
  });

  it('does not search when the lowest price is above the highest', async () => {
    t = await openCatalogPage('/products');
    (await t.request(searchUrl())).flush(productPage([]));
    await t.settle();

    t.type('minPrice', '50');
    t.type('maxPrice', '10');
    t.button('Buscar').click();
    await t.settle();

    expect(t.page().textContent).toContain('El precio mínimo no puede ser mayor que el máximo.');
    expect(t.router.url).toBe('/products');
  });

  it('clears the filters', async () => {
    t = await openCatalogPage('/products?q=cable');
    (await t.request(searchUrl('&q=cable'))).flush(productPage([]));
    await t.settle();

    t.button('Limpiar').click();

    (await t.request(searchUrl())).flush(productPage([]));
    await t.settle();
    expect(t.router.url).toBe('/products');
    expect(input('text')?.value).toBe('');
  });
});
