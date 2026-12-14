import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AuthSession } from '../../core/auth/auth-session';
import { PricePipe } from '../../shared/price.pipe';
import { OrdersApi } from './orders-api';
import { discountLabel, originLabel } from './orders.models';

/** One order: its lines as they were bought, the discounts it got and its totals. */
@Component({
  selector: 'app-order-detail-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatProgressBarModule,
    MatTableModule,
    PricePipe,
    RouterLink,
  ],
  templateUrl: './order-detail-page.html',
  styleUrl: './orders.scss',
})
export class OrderDetailPage {
  private readonly api = inject(OrdersApi);
  private readonly session = inject(AuthSession);

  private readonly orderId = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((params) => params.get('id') ?? '')),
    { requireSync: true },
  );
  protected readonly order = rxResource({
    params: () => this.orderId(),
    stream: ({ params }) => this.api.get(params),
  });
  /** A customer only ever sees their own orders, so the customer is shown to administrators. */
  protected readonly isAdmin = computed(() => this.session.role() === 'ADMIN');
  protected readonly columns = ['name', 'sku', 'quantity', 'unitPrice', 'lineTotal'];
  protected readonly originLabel = originLabel;
  protected readonly discountLabel = discountLabel;

  protected loadErrorMessage(error: unknown): string {
    const problem = toProblemDetail(error);
    // Another customer's order is a 404 too, so that it does not reveal it exists.
    return problem.status === 404 || problem.status === 400
      ? 'No se encontró la orden.'
      : problemMessage(problem);
  }
}
