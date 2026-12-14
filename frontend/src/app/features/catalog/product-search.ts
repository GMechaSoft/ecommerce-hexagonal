import { Params, ParamMap } from '@angular/router';
import { DEFAULT_PAGE_SIZE, PageQuery, pageQueryFrom } from '../../core/api/page';
import { AMOUNT_PATTERN, textOrNull } from '../../shared/forms';
import { PRODUCT_SORTS, PRODUCT_STATUSES, ProductSort, ProductStatus } from './catalog.models';

/**
 * A product search, as kept in the address bar so it can be shared, reloaded or reached with
 * the back button. An absent filter is `null`.
 */
export interface ProductSearch extends PageQuery {
  text: string | null;
  category: string | null;
  /** Amounts as typed, such as `"12.50"`, so they reach the API without rounding. */
  minPrice: string | null;
  maxPrice: string | null;
  status: ProductStatus;
  sort: ProductSort;
}

/**
 * Reads the search from the query string. Anything that the API would reject is dropped, so a
 * hand-edited address still shows results instead of an error.
 */
export function productSearchFrom(params: ParamMap): ProductSearch {
  const minPrice = amountOrNull(params.get('minPrice'));
  const maxPrice = amountOrNull(params.get('maxPrice'));
  const pricesInOrder = minPrice === null || maxPrice === null || +minPrice <= +maxPrice;
  return {
    ...pageQueryFrom(params),
    text: textOrNull(params.get('q')),
    category: textOrNull(params.get('category')),
    minPrice,
    maxPrice: pricesInOrder ? maxPrice : null,
    status: oneOf(PRODUCT_STATUSES, params.get('status')) ?? 'ACTIVE',
    sort: oneOf(PRODUCT_SORTS, params.get('sort')) ?? 'NAME',
  };
}

/**
 * The query string of a search, without the values that are already the default, so the
 * address stays short. `queryParamsHandling` must not be `merge`: a filter that is cleared
 * has to leave the address.
 */
export function toQueryParams(search: ProductSearch): Params {
  const params: Params = {};
  if (search.text !== null) params['q'] = search.text;
  if (search.category !== null) params['category'] = search.category;
  if (search.minPrice !== null) params['minPrice'] = search.minPrice;
  if (search.maxPrice !== null) params['maxPrice'] = search.maxPrice;
  if (search.status !== 'ACTIVE') params['status'] = search.status;
  if (search.sort !== 'NAME') params['sort'] = search.sort;
  if (search.page !== 0) params['page'] = search.page;
  if (search.size !== DEFAULT_PAGE_SIZE) params['size'] = search.size;
  return params;
}

function amountOrNull(value: string | null): string | null {
  const trimmed = value?.trim() ?? '';
  return AMOUNT_PATTERN.test(trimmed) ? trimmed : null;
}

function oneOf<T extends string>(allowed: readonly T[], value: string | null): T | null {
  return allowed.find((candidate) => candidate === value) ?? null;
}
