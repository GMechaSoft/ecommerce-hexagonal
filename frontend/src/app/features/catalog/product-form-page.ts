import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { rxResource, takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map, Observable } from 'rxjs';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import {
  amount,
  fieldError,
  notBlank,
  positiveAmount,
  showServerErrors,
  textOrNull,
  wholeNumber,
} from '../../shared/forms';
import { CatalogApi } from './catalog-api';
import { Product, PRODUCT_LIMITS, SKU_PATTERN } from './catalog.models';

const skuShape: ValidatorFn = (control) =>
  control.value === '' || SKU_PATTERN.test(String(control.value).trim()) ? null : { sku: true };

/**
 * Creates a product (`/products/new`) or edits one (`/products/:id/edit`). The SKU and the
 * initial stock are only set when creating: the SKU never changes, and the stock is managed
 * by the inventory.
 */
@Component({
  selector: 'app-product-form-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './product-form-page.html',
  styleUrl: './catalog.scss',
})
export class ProductFormPage {
  private readonly api = inject(CatalogApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  /** `null` when creating. */
  private readonly productId = toSignal(
    this.route.paramMap.pipe(map((params) => params.get('id'))),
    { requireSync: true },
  );
  protected readonly isEdit = computed(() => this.productId() !== null);
  /** Idle when creating: a resource does not load while its params are `undefined`. */
  protected readonly product = rxResource({
    params: () => this.productId() ?? undefined,
    stream: ({ params }) => this.api.get(params),
  });

  protected readonly form = inject(NonNullableFormBuilder).group({
    sku: [
      '',
      [Validators.required, notBlank, Validators.maxLength(PRODUCT_LIMITS.skuMaxLength), skuShape],
    ],
    name: ['', [Validators.required, notBlank, Validators.maxLength(PRODUCT_LIMITS.nameMaxLength)]],
    description: ['', Validators.maxLength(PRODUCT_LIMITS.descriptionMaxLength)],
    category: [
      '',
      [Validators.required, notBlank, Validators.maxLength(PRODUCT_LIMITS.categoryMaxLength)],
    ],
    price: ['', [Validators.required, amount, positiveAmount]],
    initialStock: [
      '',
      [Validators.required, wholeNumber, Validators.max(PRODUCT_LIMITS.initialStockMax)],
    ],
  });
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly fieldError = fieldError;
  protected readonly limits = PRODUCT_LIMITS;

  constructor() {
    // Disabled controls are not validated, and the update request does not carry them.
    effect(() => {
      if (this.isEdit()) {
        untracked(() => {
          this.form.controls.sku.disable();
          this.form.controls.initialStock.disable();
        });
      }
    });
    effect(() => {
      if (this.product.hasValue()) {
        const product = this.product.value();
        untracked(() => this.fill(product));
      }
    });
  }

  protected loadErrorMessage(error: unknown): string {
    const problem = toProblemDetail(error);
    return problem.status === 404 || problem.status === 400
      ? 'No se encontró el producto.'
      : problemMessage(problem);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.save()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (product) => {
          this.snackBar.open(this.isEdit() ? 'Producto guardado.' : 'Producto creado.', 'OK', {
            duration: 4000,
          });
          // From `new`, `..` is the catalog; from `:id/edit`, it is the product.
          const target = this.isEdit() ? ['..'] : ['..', product.id];
          void this.router.navigate(target, { relativeTo: this.route });
        },
        error: (error: unknown) => this.showError(error),
      });
  }

  private save(): Observable<Product> {
    const { sku, name, description, category, price, initialStock } = this.form.getRawValue();
    const data = {
      name: name.trim(),
      description: textOrNull(description),
      category: category.trim(),
      price: Number(price),
    };
    const id = this.productId();
    return id === null
      ? this.api.create({ ...data, sku: sku.trim(), initialStock: Number(initialStock) })
      : this.api.update(id, data);
  }

  private fill(product: Product): void {
    this.form.patchValue({
      sku: product.sku,
      name: product.name,
      description: product.description ?? '',
      category: product.category,
      price: product.price.toFixed(2),
    });
  }

  private showError(error: unknown): void {
    const problem = toProblemDetail(error);
    if (problem.status === 409 && !this.isEdit()) {
      showServerErrors(this.form, { sku: 'Ya existe un producto con este SKU.' });
      this.fail(null);
    } else if (showServerErrors(this.form, problem.fieldErrors)) {
      this.fail(null);
    } else {
      this.fail(problemMessage(problem));
    }
  }

  private fail(message: string | null): void {
    this.errorMessage.set(message);
    this.submitting.set(false);
  }
}
