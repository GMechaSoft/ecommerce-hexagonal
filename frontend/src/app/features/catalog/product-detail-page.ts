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
import { MatCardModule } from '@angular/material/card';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { filter, map, of, switchMap, tap } from 'rxjs';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AuthSession } from '../../core/auth/auth-session';
import { injectConfirm } from '../../shared/confirm-dialog';
import { PricePipe } from '../../shared/price.pipe';
import { CatalogApi } from './catalog-api';
import { Product } from './catalog.models';

/** One product. An administrator can also edit it and activate or deactivate it. */
@Component({
  selector: 'app-product-detail-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, MatButtonModule, MatCardModule, MatProgressBarModule, PricePipe, RouterLink],
  templateUrl: './product-detail-page.html',
  styleUrl: './catalog.scss',
})
export class ProductDetailPage {
  private readonly api = inject(CatalogApi);
  private readonly session = inject(AuthSession);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly confirm = injectConfirm();

  private readonly productId = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((params) => params.get('id') ?? '')),
    { requireSync: true },
  );
  protected readonly product = rxResource({
    params: () => this.productId(),
    stream: ({ params }) => this.api.get(params),
  });
  protected readonly isAdmin = computed(() => this.session.role() === 'ADMIN');
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected loadErrorMessage(error: unknown): string {
    const problem = toProblemDetail(error);
    // An id that is not a UUID is a 400, and an inactive product is a 404 for everyone but
    // administrators; for the user, all of them mean the same.
    return problem.status === 404 || problem.status === 400
      ? 'No se encontró el producto.'
      : problemMessage(problem);
  }

  protected toggleStatus(product: Product): void {
    if (this.saving()) {
      return;
    }
    const active = !product.active;
    // Deactivating takes the product out of the catalog and of new orders, so it asks first.
    const confirmed = active
      ? of(true)
      : this.confirm({
          title: 'Desactivar producto',
          message: `${product.name} dejará de mostrarse y de venderse hasta que se active de nuevo.`,
          confirmLabel: 'Desactivar',
        });
    confirmed
      .pipe(
        filter(Boolean),
        tap(() => {
          this.saving.set(true);
          this.errorMessage.set(null);
        }),
        switchMap(() => this.api.changeStatus(product.id, active)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (updated) => {
          this.product.set(updated);
          this.saving.set(false);
          this.snackBar.open(
            updated.active ? 'Producto activado.' : 'Producto desactivado.',
            'OK',
            { duration: 4000 },
          );
        },
        error: (error: unknown) => {
          this.errorMessage.set(problemMessage(toProblemDetail(error)));
          this.saving.set(false);
        },
      });
  }
}
