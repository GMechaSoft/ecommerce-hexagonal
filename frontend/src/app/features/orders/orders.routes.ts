import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { OrderCreatePage } from './order-create-page';
import { OrderDetailPage } from './order-detail-page';
import { OrderListPage } from './order-list-page';

/**
 * Orders, under `/orders`. `app.routes.ts` loads them lazily for any signed-in user; only a
 * customer places orders. `new` goes before `:id` so it is not read as an id.
 */
const ordersRoutes: Routes = [
  {
    path: '',
    providers: [provideSpanishPaginator()],
    children: [
      { path: '', component: OrderListPage, title: 'Órdenes · E-commerce' },
      {
        path: 'new',
        canMatch: [roleGuard('CUSTOMER')],
        component: OrderCreatePage,
        title: 'Nueva orden · E-commerce',
      },
      { path: ':id', component: OrderDetailPage, title: 'Orden · E-commerce' },
    ],
  },
];

export default ordersRoutes;
