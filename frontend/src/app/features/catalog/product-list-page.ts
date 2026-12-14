import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  untracked,
} from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { PAGE_SIZE_OPTIONS } from '../../core/api/page';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AuthSession } from '../../core/auth/auth-session';
import { amount, fieldError, textOrNull } from '../../shared/forms';
import { PricePipe } from '../../shared/price.pipe';
import { CatalogApi } from './catalog-api';
import {
  PRODUCT_LIMITS,
  PRODUCT_SORTS,
  PRODUCT_STATUSES,
  ProductSort,
  ProductStatus,
  sortLabel,
  statusLabel,
} from './catalog.models';
import { ProductSearch, productSearchFrom, toQueryParams } from './product-search';

/** On the filters: the lowest price must not be above the highest, as the API requires. */
const priceRangeInOrder: ValidatorFn = (group) => {
  const min: unknown = group.get('minPrice')?.value;
  const max: unknown = group.get('maxPrice')?.value;
  if (typeof min !== 'string' || typeof max !== 'string' || min === '' || max === '') {
    return null;
  }
  return Number(min) <= Number(max) ? null : { priceRange: true };
};

/**
 * Product search. The filters and the page live in the address bar: the form only edits them,
 * and the results always follow the address.
 */
@Component({
  selector: 'app-product-list-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatSelectModule,
    MatTableModule,
    PricePipe,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './product-list-page.html',
  styleUrl: './catalog.scss',
})
export class ProductListPage {
  private readonly api = inject(CatalogApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly session = inject(AuthSession);

  private readonly search = toSignal(this.route.queryParamMap.pipe(map(productSearchFrom)), {
    requireSync: true,
  });
  protected readonly products = rxResource({
    params: () => this.search(),
    stream: ({ params }) => this.api.search(params),
  });
  protected readonly isAdmin = computed(() => this.session.role() === 'ADMIN');
  protected readonly columns = computed(() =>
    this.isAdmin()
      ? ['name', 'sku', 'category', 'price', 'status']
      : ['name', 'sku', 'category', 'price'],
  );

  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly filters = this.fb.group(
    {
      text: ['', Validators.maxLength(PRODUCT_LIMITS.nameMaxLength)],
      category: ['', Validators.maxLength(PRODUCT_LIMITS.categoryMaxLength)],
      minPrice: ['', amount],
      maxPrice: ['', amount],
      status: this.fb.control<ProductStatus>('ACTIVE'),
      sort: this.fb.control<ProductSort>('NAME'),
    },
    { validators: priceRangeInOrder },
  );
  protected readonly sorts = PRODUCT_SORTS;
  protected readonly statuses = PRODUCT_STATUSES;
  protected readonly sortLabel = sortLabel;
  protected readonly statusLabel = statusLabel;
  protected readonly fieldError = fieldError;
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;

  constructor() {
    // The address is the source of truth: when it changes (back button, a shared link), the
    // form shows what is being searched.
    effect(() => {
      const search = this.search();
      untracked(() =>
        this.filters.setValue({
          text: search.text ?? '',
          category: search.category ?? '',
          minPrice: search.minPrice ?? '',
          maxPrice: search.maxPrice ?? '',
          status: search.status,
          sort: search.sort,
        }),
      );
    });
  }

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  /** Searches with the filters of the form, from the first page. */
  protected apply(): void {
    if (this.filters.invalid) {
      this.filters.markAllAsTouched();
      return;
    }
    const { text, category, minPrice, maxPrice, status, sort } = this.filters.getRawValue();
    this.navigate({
      text: textOrNull(text),
      category: textOrNull(category),
      minPrice: textOrNull(minPrice),
      maxPrice: textOrNull(maxPrice),
      status,
      sort,
      page: 0,
      size: this.search().size,
    });
  }

  protected clear(): void {
    void this.router.navigate([], { relativeTo: this.route });
  }

  protected changePage({ pageIndex, pageSize }: PageEvent): void {
    this.navigate({ ...this.search(), page: pageIndex, size: pageSize });
  }

  private navigate(search: ProductSearch): void {
    void this.router.navigate([], { relativeTo: this.route, queryParams: toQueryParams(search) });
  }
}
