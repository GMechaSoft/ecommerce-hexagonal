import { DatePipe } from '@angular/common';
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
import { UsersApi } from './users-api';
import { roleLabel } from './users.models';

/**
 * The users, one page at a time. The page lives in the address bar (`?page=1&size=20`), so a
 * reload or the back button shows the same page.
 */
@Component({
  selector: 'app-user-list-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe,
    MatButtonModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatTableModule,
    RouterLink,
  ],
  templateUrl: './user-list-page.html',
  styleUrl: './users.scss',
})
export class UserListPage {
  private readonly api = inject(UsersApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  private readonly pageQuery = toSignal(this.route.queryParamMap.pipe(map(pageQueryFrom)), {
    requireSync: true,
  });
  protected readonly users = rxResource({
    params: () => this.pageQuery(),
    stream: ({ params }) => this.api.list(params),
  });

  protected readonly columns = ['fullName', 'email', 'role', 'status', 'createdAt'];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;
  protected readonly roleLabel = roleLabel;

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
