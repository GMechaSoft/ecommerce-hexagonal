import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page, PageQuery } from '../../core/api/page';
import { AdjustStockRequest, StockItem } from './inventory.models';

/** `/api/inventory`, only for `ADMIN`. Stock is never set: each adjustment adds or removes. */
@Injectable({ providedIn: 'root' })
export class InventoryApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${inject(API_BASE_URL)}/inventory`;

  /** Every product, inactive ones included, by name. */
  list({ page, size }: PageQuery): Observable<Page<StockItem>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<StockItem>>(this.baseUrl, { params });
  }

  /** Returns the stock after the adjustment. */
  adjust(productId: string, request: AdjustStockRequest): Observable<StockItem> {
    return this.http.post<StockItem>(
      `${this.baseUrl}/${encodeURIComponent(productId)}/adjustments`,
      request,
    );
  }
}
