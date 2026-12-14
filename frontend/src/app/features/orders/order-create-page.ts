import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormArray,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { fieldError, textOrNull, wholeNumber } from '../../shared/forms';
import { PricePipe } from '../../shared/price.pipe';
import { OrdersApi } from './orders-api';
import { ORDER_LIMITS, OrderableProduct } from './orders.models';

type LineForm = FormGroup<{
  product: FormControl<OrderableProduct>;
  quantity: FormControl<string>;
}>;

/** In cents, so that adding prices with decimals does not drift. */
function lineCents(line: LineForm): number {
  return Math.round(line.controls.product.value.price * 100) * Number(line.controls.quantity.value);
}

/**
 * A customer builds an order: searches active products, adds them with a quantity and
 * confirms. Prices and discounts are the ones the API applies when the order is placed.
 */
@Component({
  selector: 'app-order-create-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    PricePipe,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './order-create-page.html',
  styleUrl: './orders.scss',
})
export class OrderCreatePage {
  private readonly api = inject(OrdersApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly searchForm = this.fb.group({ text: ['', Validators.maxLength(150)] });
  /** The text searched last; the results stay idle until the first search. */
  private readonly searchedText = signal<string | undefined>(undefined);
  protected readonly results = rxResource({
    params: () => this.searchedText(),
    stream: ({ params }) => this.api.searchProducts(params),
  });

  protected readonly lines: FormArray<LineForm> = this.fb.array<LineForm>([]);
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly fieldError = fieldError;
  protected readonly limits = ORDER_LIMITS;

  protected searchProducts(): void {
    // An empty search lists the first active products, which also helps to start.
    if (this.searchForm.invalid) {
      return;
    }
    this.searchedText.set(textOrNull(this.searchForm.controls.text.value) ?? '');
  }

  protected searchErrorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  /** Adds the product, or one more unit if it is already in the order: a product goes once. */
  protected add(product: OrderableProduct): void {
    this.errorMessage.set(null);
    const existing = this.lines.controls.find((line) => line.value.product?.id === product.id);
    if (existing !== undefined) {
      const quantity = Number(existing.controls.quantity.value);
      if (Number.isSafeInteger(quantity) && quantity < ORDER_LIMITS.maxQuantity) {
        existing.controls.quantity.setValue(String(quantity + 1));
      }
      return;
    }
    if (this.lines.length >= ORDER_LIMITS.maxLines) {
      this.errorMessage.set(`Una orden admite como máximo ${ORDER_LIMITS.maxLines} productos.`);
      return;
    }
    this.lines.push(
      this.fb.group({
        product: this.fb.control(product),
        quantity: this.fb.control('1', [
          Validators.required,
          wholeNumber,
          Validators.min(1),
          Validators.max(ORDER_LIMITS.maxQuantity),
        ]),
      }),
    );
  }

  protected remove(index: number): void {
    this.lines.removeAt(index);
  }

  /** What the lines add up to before discounts; `null` while a quantity is not valid. */
  protected subtotal(): number | null {
    if (this.lines.invalid) {
      return null;
    }
    const cents = this.lines.controls.reduce((sum, line) => sum + lineCents(line), 0);
    return cents / 100;
  }

  protected lineAmount(line: LineForm): number | null {
    return line.controls.quantity.valid ? lineCents(line) / 100 : null;
  }

  protected submit(): void {
    if (this.submitting() || this.lines.length === 0) {
      return;
    }
    if (this.lines.invalid) {
      this.lines.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.errorMessage.set(null);
    const lines = this.lines.controls.map((line) => ({
      productId: line.controls.product.value.id,
      quantity: Number(line.controls.quantity.value),
    }));
    this.api
      .place({ lines })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (order) => {
          this.snackBar.open('Orden creada.', 'OK', { duration: 4000 });
          void this.router.navigate(['..', order.id], { relativeTo: this.route });
        },
        error: (error: unknown) => {
          const problem = toProblemDetail(error);
          this.errorMessage.set(
            problem.status === 422
              ? 'Algún producto ya no está disponible o no tiene stock suficiente para la ' +
                  'cantidad pedida. Revisa la orden.'
              : problemMessage(problem),
          );
          this.submitting.set(false);
        },
      });
  }
}
