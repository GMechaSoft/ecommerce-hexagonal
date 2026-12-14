import { Params, ParamMap } from '@angular/router';
import { DEFAULT_PAGE_SIZE, PageQuery, pageQueryFrom } from '../../core/api/page';
import { AUDIT_ACTIONS, AuditAction } from './audit.models';

/**
 * An audit search, as kept in the address bar. The dates are days in the browser's time zone,
 * both included, such as `2026-12-14`; an absent filter is `null`.
 */
export interface AuditSearch extends PageQuery {
  actorId: string | null;
  action: AuditAction | null;
  from: string | null;
  to: string | null;
}

const DAY_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Reads the search from the query string, dropping what the API would reject. */
export function auditSearchFrom(params: ParamMap): AuditSearch {
  const from = dayOrNull(params.get('from'));
  const to = dayOrNull(params.get('to'));
  const actorId = params.get('actor');
  return {
    ...pageQueryFrom(params),
    actorId: actorId !== null && UUID_PATTERN.test(actorId) ? actorId : null,
    action: AUDIT_ACTIONS.find((action) => action === params.get('action')) ?? null,
    from,
    // ISO days compare as text; a range that ends before it starts keeps only its start.
    to: from === null || to === null || from <= to ? to : null,
  };
}

/** The query string of a search, without the defaults. */
export function toQueryParams(search: AuditSearch): Params {
  const params: Params = {};
  if (search.actorId !== null) params['actor'] = search.actorId;
  if (search.action !== null) params['action'] = search.action;
  if (search.from !== null) params['from'] = search.from;
  if (search.to !== null) params['to'] = search.to;
  if (search.page !== 0) params['page'] = search.page;
  if (search.size !== DEFAULT_PAGE_SIZE) params['size'] = search.size;
  return params;
}

/**
 * The instants the API expects: `from` is the start of the first day and `to` the start of
 * the day after the last one, because the API includes `from` and excludes `to`.
 */
export function instantRange(search: AuditSearch): { from: string | null; to: string | null } {
  return {
    from: search.from === null ? null : startOfDay(search.from, 0),
    to: search.to === null ? null : startOfDay(search.to, 1),
  };
}

function startOfDay(day: string, plusDays: number): string {
  const [year, month, date] = day.split('-').map(Number);
  return new Date(year, month - 1, date + plusDays).toISOString();
}

/** A real calendar day: `2026-02-30` is not. */
function dayOrNull(value: string | null): string | null {
  if (value === null || !DAY_PATTERN.test(value)) {
    return null;
  }
  const [year, month, date] = value.split('-').map(Number);
  const parsed = new Date(year, month - 1, date);
  return parsed.getFullYear() === year &&
    parsed.getMonth() === month - 1 &&
    parsed.getDate() === date
    ? value
    : null;
}
