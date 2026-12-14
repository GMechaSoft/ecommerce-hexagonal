import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page } from '../../core/api/page';
import { AuditSearch, instantRange } from './audit-search';
import { AuditRecord } from './audit.models';

/** `GET /api/audit`, only for `ADMIN`. */
@Injectable({ providedIn: 'root' })
export class AuditApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${inject(API_BASE_URL)}/audit`;

  search(search: AuditSearch): Observable<Page<AuditRecord>> {
    const { from, to } = instantRange(search);
    let params = new HttpParams().set('page', search.page).set('size', search.size);
    if (search.actorId !== null) params = params.set('actorId', search.actorId);
    if (search.action !== null) params = params.set('action', search.action);
    if (from !== null) params = params.set('from', from);
    if (to !== null) params = params.set('to', to);
    return this.http.get<Page<AuditRecord>>(this.baseUrl, { params });
  }
}
