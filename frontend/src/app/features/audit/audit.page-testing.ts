import { Page } from '../../core/api/page';
import { AuditRecord } from './audit.models';
// Loads the lazy chunk once, when the spec file is imported (see `openRoutedPage`).
import './audit.routes';

export const ANA_ID = '3f2a1b4c-5d6e-4f70-8a9b-0c1d2e3f4a5b';

export function auditRecord(overrides: Partial<AuditRecord> = {}): AuditRecord {
  return {
    id: 'e-1',
    occurredAt: '2026-12-14T15:30:05Z',
    actorId: ANA_ID,
    actorEmail: 'ana@example.com',
    action: 'STOCK_ADJUSTED',
    targetType: 'PRODUCT',
    targetId: 'p-1',
    details: { type: 'INCREASE', quantity: '5', stock: '17' },
    ...overrides,
  };
}

export function auditPage(
  items: AuditRecord[],
  overrides: Partial<Page<AuditRecord>> = {},
): Page<AuditRecord> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}
