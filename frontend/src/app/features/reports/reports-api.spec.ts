import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ReportsApi } from './reports-api';
import { activeProductPage, topCustomer, topProduct } from './reports.page-testing';

describe('ReportsApi', () => {
  let api: ReportsApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ReportsApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('reads one page of active products', () => {
    api.activeProducts({ page: 2, size: 50 }).subscribe();

    backend.expectOne('/api/reports/active-products?page=2&size=50').flush(activeProductPage([]));
  });

  it('reads the two tops', () => {
    api.topSellingProducts().subscribe();
    api.topCustomers().subscribe();

    backend.expectOne('/api/reports/top-selling-products').flush([topProduct()]);
    backend.expectOne('/api/reports/top-customers').flush([topCustomer()]);
  });
});
