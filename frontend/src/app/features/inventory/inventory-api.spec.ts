import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { InventoryApi } from './inventory-api';
import { stockItem, stockPage } from './inventory.page-testing';

describe('InventoryApi', () => {
  let api: InventoryApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(InventoryApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('lists one page of stock', () => {
    api.list({ page: 1, size: 50 }).subscribe();

    backend.expectOne('/api/inventory?page=1&size=50').flush(stockPage([stockItem()]));
  });

  it('sends an adjustment', () => {
    let received: unknown;

    api.adjust('../x', { type: 'DECREASE', quantity: 2 }).subscribe((r) => (received = r));

    const request = backend.expectOne('/api/inventory/..%2Fx/adjustments');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ type: 'DECREASE', quantity: 2 });
    request.flush(stockItem({ stock: 10 }));
    expect(received).toEqual(stockItem({ stock: 10 }));
  });
});
