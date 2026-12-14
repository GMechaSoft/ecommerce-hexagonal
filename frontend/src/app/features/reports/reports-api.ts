import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page, PageQuery } from '../../core/api/page';
import { ActiveProductRow, TopCustomerRow, TopSellingProductRow } from './reports.models';

/** `/api/reports`, only for `ADMIN`. The two tops cover all the history and have up to 5 rows. */
@Injectable({ providedIn: 'root' })
export class ReportsApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${inject(API_BASE_URL)}/reports`;

  activeProducts({ page, size }: PageQuery): Observable<Page<ActiveProductRow>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<ActiveProductRow>>(`${this.baseUrl}/active-products`, { params });
  }

  topSellingProducts(): Observable<TopSellingProductRow[]> {
    return this.http.get<TopSellingProductRow[]>(`${this.baseUrl}/top-selling-products`);
  }

  topCustomers(): Observable<TopCustomerRow[]> {
    return this.http.get<TopCustomerRow[]>(`${this.baseUrl}/top-customers`);
  }
}
