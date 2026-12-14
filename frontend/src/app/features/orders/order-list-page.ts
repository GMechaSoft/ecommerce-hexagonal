import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { rxResource, takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { filter, map, switchMap, tap } from 'rxjs';
import { PAGE_SIZE_OPTIONS, pageQueryFrom } from '../../core/api/page';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AuthSession } from '../../core/auth/auth-session';
import { injectConfirm } from '../../shared/confirm-dialog';
import { PricePipe } from '../../shared/price.pipe';
import { OrdersApi } from './orders-api';
import { originLabel } from './orders.models';

/**
 * Orders, most recent first: a customer's own, or every order for an administrator. A
 * customer starts new orders from here.
 */
@Component({
  selector: 'app-order-list-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe,
    MatButtonModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatTableModule,
    PricePipe,
    RouterLink,
  ],
  templateUrl: './order-list-page.html',
  styleUrl: './orders.scss',
})
export class OrderListPage {
  private readonly api = inject(OrdersApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly session = inject(AuthSession);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly confirm = injectConfirm();

  private readonly pageQuery = toSignal(this.route.queryParamMap.pipe(map(pageQueryFrom)), {
    requireSync: true,
  });
  protected readonly orders = rxResource({
    params: () => this.pageQuery(),
    stream: ({ params }) => this.api.list(params),
  });
  protected readonly isCustomer = computed(() => this.session.role() === 'CUSTOMER');
  protected readonly columns = computed(() =>
    this.isCustomer()
      ? ['placedAt', 'origin', 'lines', 'discount', 'total']
      : ['placedAt', 'customer', 'origin', 'lines', 'discount', 'total'],
  );
  protected readonly placingRandom = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;
  protected readonly originLabel = originLabel;

  protected loadErrorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  /** The system chooses the products; it asks first because the order cannot be undone. */
  protected placeRandom(): void {
    if (this.placingRandom()) {
      return;
    }
    this.confirm({
      title: 'Orden aleatoria',
      message:
        'El sistema elegirá de 1 a 3 productos disponibles y sus cantidades, con el descuento de ' +
        'orden aleatoria. Una orden no se puede cancelar.',
      confirmLabel: 'Comprar',
    })
      .pipe(
        filter(Boolean),
        tap(() => {
          this.placingRandom.set(true);
          this.errorMessage.set(null);
        }),
        switchMap(() => this.api.placeRandom()),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (order) => {
          this.snackBar.open('Orden creada.', 'OK', { duration: 4000 });
          void this.router.navigate([order.id], { relativeTo: this.route });
        },
        error: (error: unknown) => {
          const problem = toProblemDetail(error);
          this.errorMessage.set(
            problem.status === 422
              ? 'No hay productos disponibles para una orden aleatoria.'
              : problemMessage(problem),
          );
          this.placingRandom.set(false);
        },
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
