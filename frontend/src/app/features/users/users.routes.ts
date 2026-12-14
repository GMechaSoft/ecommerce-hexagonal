import { Routes } from '@angular/router';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { UserCreatePage } from './user-create-page';
import { UserDetailPage } from './user-detail-page';
import { UserListPage } from './user-list-page';

/**
 * User management, under `/users`. `app.routes.ts` loads it lazily and only for `ADMIN`, so
 * these routes need no guard of their own.
 */
const usersRoutes: Routes = [
  {
    path: '',
    providers: [provideSpanishPaginator()],
    children: [
      { path: '', component: UserListPage, title: 'Usuarios · E-commerce' },
      { path: 'new', component: UserCreatePage, title: 'Nuevo usuario · E-commerce' },
      { path: ':id', component: UserDetailPage, title: 'Usuario · E-commerce' },
    ],
  },
];

export default usersRoutes;
