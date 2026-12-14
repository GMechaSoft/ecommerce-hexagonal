import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page, PageQuery } from '../../core/api/page';
import { Order, OrderableProduct, PlaceOrderRequest } from './orders.models';

/** How many products the order page offers for one search. */
const PRODUCT_RESULTS = 10;

/**
 * `/api/orders`, plus the public product search to fill an order. Placing an order is for
 * `CUSTOMER`; a customer reads their own orders and an administrator reads them all.
 */
@Injectable({ providedIn: 'root' })
export class OrdersApi {
  private readonly http = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);
  private readonly baseUrl = `${this.apiBaseUrl}/orders`;

  /** Most recent first. */
  list({ page, size }: PageQuery): Observable<Page<Order>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Order>>(this.baseUrl, { params });
  }

  get(id: string): Observable<Order> {
    return this.http.get<Order>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  place(request: PlaceOrderRequest): Observable<Order> {
    return this.http.post<Order>(this.baseUrl, request);
  }

  /** The system picks the products and quantities, and the order gets its own discount. */
  placeRandom(): Observable<Order> {
    return this.http.post<Order>(`${this.baseUrl}/random`, null);
  }

  /** Active products whose SKU, name or description contain `text`. */
  searchProducts(text: string): Observable<OrderableProduct[]> {
    const params = new HttpParams().set('q', text).set('size', PRODUCT_RESULTS);
    return this.http
      .get<Page<OrderableProduct>>(`${this.apiBaseUrl}/products`, { params })
      .pipe(map((page) => page.items));
  }
}
