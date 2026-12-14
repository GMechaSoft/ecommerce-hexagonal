import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page } from '../../core/api/page';
import { CreateProductRequest, Product, UpdateProductRequest } from './catalog.models';
import { ProductSearch } from './product-search';

/**
 * `/api/products`. Searching and reading are public and only see active products, unless the
 * caller is `ADMIN`; every change is for `ADMIN`.
 */
@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${inject(API_BASE_URL)}/products`;

  search(search: ProductSearch): Observable<Page<Product>> {
    let params = new HttpParams()
      .set('status', search.status)
      .set('sort', search.sort)
      .set('page', search.page)
      .set('size', search.size);
    const filters = {
      q: search.text,
      category: search.category,
      minPrice: search.minPrice,
      maxPrice: search.maxPrice,
    };
    for (const [name, value] of Object.entries(filters)) {
      if (value !== null) {
        params = params.set(name, value);
      }
    }
    return this.http.get<Page<Product>>(this.baseUrl, { params });
  }

  get(id: string): Observable<Product> {
    return this.http.get<Product>(this.productUrl(id));
  }

  create(request: CreateProductRequest): Observable<Product> {
    return this.http.post<Product>(this.baseUrl, request);
  }

  update(id: string, request: UpdateProductRequest): Observable<Product> {
    return this.http.put<Product>(this.productUrl(id), request);
  }

  /** Activates or deactivates; a deactivated product is no longer shown or sold. */
  changeStatus(id: string, active: boolean): Observable<Product> {
    return this.http.patch<Product>(this.productUrl(id), { active });
  }

  /** The id comes from the address bar, so it is encoded to stay a single path segment. */
  private productUrl(id: string): string {
    return `${this.baseUrl}/${encodeURIComponent(id)}`;
  }
}
