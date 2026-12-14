import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CatalogApi } from './catalog-api';
import { product, productPage } from './catalog.page-testing';

describe('CatalogApi', () => {
  let api: CatalogApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(CatalogApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('searches with the filters that are set and leaves the rest out', () => {
    api
      .search({
        text: 'cable',
        category: null,
        minPrice: '10.50',
        maxPrice: null,
        status: 'ANY',
        sort: 'PRICE_ASC',
        page: 1,
        size: 10,
      })
      .subscribe();

    backend
      .expectOne('/api/products?status=ANY&sort=PRICE_ASC&page=1&size=10&q=cable&minPrice=10.50')
      .flush(productPage([product()]));
  });

  it('creates a product', () => {
    const body = {
      sku: 'USB-C-1M',
      name: 'Cable USB-C',
      description: null,
      category: 'Accesorios',
      price: 1250.5,
      initialStock: 10,
    };

    api.create(body).subscribe();

    const request = backend.expectOne('/api/products');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush(product(), { status: 201, statusText: 'Created' });
  });

  it('replaces the editable data of a product', () => {
    const body = { name: 'Cable', description: null, category: 'Cables', price: 10 };

    api.update(product().id, body).subscribe();

    const request = backend.expectOne(`/api/products/${product().id}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(body);
    request.flush(product());
  });

  it('changes the status of a product', () => {
    api.changeStatus('../x', false).subscribe();

    const request = backend.expectOne('/api/products/..%2Fx');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ active: false });
    request.flush(product({ active: false }));
  });
});
