import { ParamMap } from '@angular/router';

/** `Page<T>` from the backend: one zero-based page of a list. */
export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
}

/** The page sizes the lists offer; the backend accepts up to 100. */
export const PAGE_SIZE_OPTIONS = [10, 20, 50] as const;

export const DEFAULT_PAGE_SIZE = 20;

/** The page of a list to show, as kept in the address bar (`?page=2&size=50`). */
export interface PageQuery {
  page: number;
  size: number;
}

/**
 * Reads `page` and `size` from the query string. The address bar can hold anything, so an
 * invalid value falls back to the first page or the default size instead of reaching the API.
 */
export function pageQueryFrom(params: ParamMap): PageQuery {
  const page = Number(params.get('page'));
  const size = Number(params.get('size'));
  return {
    page: Number.isSafeInteger(page) && page > 0 ? page : 0,
    size: (PAGE_SIZE_OPTIONS as readonly number[]).includes(size) ? size : DEFAULT_PAGE_SIZE,
  };
}
