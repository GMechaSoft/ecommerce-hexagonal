import { Injectable, Provider } from '@angular/core';
import { MatPaginatorIntl } from '@angular/material/paginator';

/** The texts of `mat-paginator` in Spanish. */
@Injectable()
export class SpanishPaginatorIntl extends MatPaginatorIntl {
  override itemsPerPageLabel = 'Por página:';
  override nextPageLabel = 'Página siguiente';
  override previousPageLabel = 'Página anterior';
  override firstPageLabel = 'Primera página';
  override lastPageLabel = 'Última página';

  override getRangeLabel = (page: number, pageSize: number, length: number): string => {
    if (length === 0) {
      return '0 de 0';
    }
    const start = page * pageSize;
    const end = Math.min(start + pageSize, length);
    return start < length ? `${start + 1} – ${end} de ${length}` : `0 de ${length}`;
  };
}

/**
 * For the `providers` of a lazy route with lists. It is not provided in `app.config.ts` because
 * that would put the paginator in the initial bundle of every visitor.
 */
export function provideSpanishPaginator(): Provider {
  return { provide: MatPaginatorIntl, useClass: SpanishPaginatorIntl };
}
