import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { PricePipe } from '../../shared/price.pipe';
import { ReportsApi } from './reports-api';

/** The five best-selling products of all time, by units sold. */
@Component({
  selector: 'app-top-products-report',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatProgressBarModule,
    MatTableModule,
    PricePipe,
    RouterLink,
  ],
  templateUrl: './top-products-report.html',
  styleUrl: './reports.scss',
})
export class TopProductsReport {
  private readonly api = inject(ReportsApi);

  protected readonly report = rxResource({ stream: () => this.api.topSellingProducts() });
  protected readonly columns = ['rank', 'name', 'sku', 'unitsSold', 'orders', 'revenue'];

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }
}
