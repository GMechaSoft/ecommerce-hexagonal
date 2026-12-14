import { DecimalPipe, formatNumber } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, LOCALE_ID } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { PAGE_SIZE_OPTIONS, pageQueryFrom } from '../../core/api/page';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AdjustStockDialog } from './adjust-stock-dialog';
import { InventoryApi } from './inventory-api';
import { StockItem } from './inventory.models';

/** The stock of every product, one page at a time, with the page in the address bar. */
@Component({
  selector: 'app-inventory-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatTableModule,
    RouterLink,
  ],
  templateUrl: './inventory-page.html',
  styleUrl: './inventory.scss',
})
export class InventoryPage {
  private readonly api = inject(InventoryApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly locale = inject(LOCALE_ID);

  private readonly pageQuery = toSignal(this.route.queryParamMap.pipe(map(pageQueryFrom)), {
    requireSync: true,
  });
  protected readonly stock = rxResource({
    params: () => this.pageQuery(),
    stream: ({ params }) => this.api.list(params),
  });

  protected readonly columns = ['name', 'sku', 'status', 'stock', 'actions'];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  protected adjust(item: StockItem): void {
    this.dialog
      .open<AdjustStockDialog, StockItem, StockItem>(AdjustStockDialog, { data: item })
      .afterClosed()
      .subscribe((updated) => {
        if (updated === undefined) {
          return;
        }
        // Only this row changed; the rest of the page stays as loaded.
        this.stock.update((page) =>
          page === undefined
            ? page
            : {
                ...page,
                items: page.items.map((row) =>
                  row.productId === updated.productId ? updated : row,
                ),
              },
        );
        const units = formatNumber(updated.stock, this.locale);
        this.snackBar.open(`Stock de ${updated.name}: ${units} unidades.`, 'OK', {
          duration: 4000,
        });
      });
  }

  protected changePage({ pageIndex, pageSize }: PageEvent): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: pageIndex, size: pageSize },
      queryParamsHandling: 'merge',
    });
  }
}
