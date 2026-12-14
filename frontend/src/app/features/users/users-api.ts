import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../core/api/api-base-url';
import { Page, PageQuery } from '../../core/api/page';
import { User } from '../../core/auth/auth.models';
import { CreateUserRequest } from './users.models';

/** User management, `/api/users`. The API allows it only to `ADMIN`. */
@Injectable({ providedIn: 'root' })
export class UsersApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${inject(API_BASE_URL)}/users`;

  list({ page, size }: PageQuery): Observable<Page<User>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<User>>(this.baseUrl, { params });
  }

  get(id: string): Observable<User> {
    return this.http.get<User>(this.userUrl(id));
  }

  create(request: CreateUserRequest): Observable<User> {
    return this.http.post<User>(this.baseUrl, request);
  }

  /** Enables or disables the account; a disabled user cannot sign in. */
  changeStatus(id: string, enabled: boolean): Observable<User> {
    return this.http.patch<User>(this.userUrl(id), { enabled });
  }

  /** The id comes from the address bar, so it is encoded to stay a single path segment. */
  private userUrl(id: string): string {
    return `${this.baseUrl}/${encodeURIComponent(id)}`;
  }
}
