import { DatePipe } from '@angular/common';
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
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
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
import { textOrNull } from '../../shared/forms';
import { AuditApi } from './audit-api';
import { AuditSearch, auditSearchFrom, toQueryParams } from './audit-search';
import {
  actionLabel,
  AUDIT_ACTIONS,
  AuditAction,
  AuditRecord,
  detailsOf,
  targetLabel,
  targetLink,
} from './audit.models';

/** `from` must not be after `to`; both are `yyyy-MM-dd`, which compare as text. */
function dayRangeInOrder(group: AbstractControl): ValidationErrors | null {
  const { from, to } = group.value as { from: string; to: string };
  return from !== '' && to !== '' && from > to ? { dayRange: true } : null;
}

/**
 * The audit log, most recent first, filtered by action, days and actor. Everything is in the
 * address bar; the actor is chosen by clicking an email, because the API filters by user id.
 */
@Component({
  selector: 'app-audit-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatSelectModule,
    MatTableModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './audit-page.html',
  styleUrl: './audit.scss',
})
export class AuditPage {
  private readonly api = inject(AuditApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly search = toSignal(this.route.queryParamMap.pipe(map(auditSearchFrom)), {
    requireSync: true,
  });
  protected readonly entries = rxResource({
    params: () => this.search(),
    stream: ({ params }) => this.api.search(params),
  });
  /** The email of the actor being filtered, once a row of theirs is loaded. */
  protected readonly actorEmail = computed(() => {
    const actorId = this.search().actorId;
    const rows = this.entries.hasValue() ? this.entries.value().items : [];
    return rows.find((row) => row.actorId === actorId)?.actorEmail ?? null;
  });

  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly filters = this.fb.group(
    {
      action: this.fb.control<AuditAction | ''>(''),
      from: [''],
      to: [''],
    },
    { validators: dayRangeInOrder },
  );
  protected readonly actions = AUDIT_ACTIONS;
  protected readonly columns = ['occurredAt', 'action', 'actor', 'target', 'details'];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;
  protected readonly actionLabel = actionLabel;
  protected readonly targetLabel = targetLabel;
  protected readonly targetLink = targetLink;
  protected readonly detailsOf = detailsOf;

  constructor() {
    // The address is the source of truth; the form follows it (back button, shared links).
    effect(() => {
      const search = this.search();
      untracked(() =>
        this.filters.setValue({
          action: search.action ?? '',
          from: search.from ?? '',
          to: search.to ?? '',
        }),
      );
    });
  }

  protected errorMessage(error: unknown): string {
    return problemMessage(toProblemDetail(error));
  }

  /** Searches with the filters of the form, from the first page; the actor filter stays. */
  protected apply(): void {
    if (this.filters.invalid) {
      this.filters.markAllAsTouched();
      return;
    }
    const { action, from, to } = this.filters.getRawValue();
    this.navigate({
      ...this.search(),
      action: action === '' ? null : action,
      from: textOrNull(from),
      to: textOrNull(to),
      page: 0,
    });
  }

  protected clear(): void {
    void this.router.navigate([], { relativeTo: this.route });
  }

  protected filterByActor(record: AuditRecord): void {
    this.navigate({ ...this.search(), actorId: record.actorId, page: 0 });
  }

  protected clearActor(): void {
    this.navigate({ ...this.search(), actorId: null, page: 0 });
  }

  protected changePage({ pageIndex, pageSize }: PageEvent): void {
    this.navigate({ ...this.search(), page: pageIndex, size: pageSize });
  }

  private navigate(search: AuditSearch): void {
    void this.router.navigate([], { relativeTo: this.route, queryParams: toQueryParams(search) });
  }
}
