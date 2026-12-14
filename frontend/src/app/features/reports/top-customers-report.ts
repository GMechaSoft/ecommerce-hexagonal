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

/** The five customers with the most orders of all time. */
@Component({
  selector: 'app-top-customers-report',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatProgressBarModule,
    MatTableModule,
    PricePipe,
    RouterLink,
  ],
  templateUrl: './top-customers-report.html',
  styleUrl: './reports.scss',
})
export class TopCustomersReport {
  private readonly api = inject(ReportsApi);

  protected readonly report = rxResource({ stream: () => this.api.topCustomers() });
  protected readonly columns = ['rank', 'fullName', 'email', 'orders', 'totalSpent'];

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }
}
