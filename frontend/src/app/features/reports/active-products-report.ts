import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { PAGE_SIZE_OPTIONS, pageQueryFrom } from '../../core/api/page';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { PricePipe } from '../../shared/price.pipe';
import { ReportsApi } from './reports-api';

/** Active products by name, with category, price and current stock; the page is in the URL. */
@Component({
  selector: 'app-active-products-report',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatTableModule,
    PricePipe,
    RouterLink,
  ],
  templateUrl: './active-products-report.html',
  styleUrl: './reports.scss',
})
export class ActiveProductsReport {
  private readonly api = inject(ReportsApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  private readonly pageQuery = toSignal(this.route.queryParamMap.pipe(map(pageQueryFrom)), {
    requireSync: true,
  });
  protected readonly report = rxResource({
    params: () => this.pageQuery(),
    stream: ({ params }) => this.api.activeProducts(params),
  });
  protected readonly columns = ['name', 'sku', 'category', 'price', 'stock'];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  protected changePage({ pageIndex, pageSize }: PageEvent): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { page: pageIndex, size: pageSize },
      queryParamsHandling: 'merge',
    });
  }
}
