import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { OrdersApi } from './orders-api';
import { order, orderable, orderPage, productPage } from './orders.page-testing';

describe('OrdersApi', () => {
  let api: OrdersApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(OrdersApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('lists one page of orders', () => {
    api.list({ page: 1, size: 10 }).subscribe();

    backend.expectOne('/api/orders?page=1&size=10').flush(orderPage([order()]));
  });

  it('places an order with its lines', () => {
    const body = { lines: [{ productId: 'p-1', quantity: 2 }] };

    api.place(body).subscribe();

    const request = backend.expectOne('/api/orders');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush(order(), { status: 201, statusText: 'Created' });
  });

  it('places a random order without a body', () => {
    api.placeRandom().subscribe();

    const request = backend.expectOne('/api/orders/random');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    request.flush(order({ origin: 'RANDOM' }), { status: 201, statusText: 'Created' });
  });

  it('searches active products and keeps only the items', () => {
    let received: unknown;

    api.searchProducts('cable').subscribe((items) => (received = items));

    backend.expectOne('/api/products?q=cable&size=10').flush(productPage([orderable()]));
    expect(received).toEqual([orderable()]);
  });

  it('encodes the order id', () => {
    api.get('../x').subscribe();

    backend.expectOne('/api/orders/..%2Fx').flush(order());
  });
});
