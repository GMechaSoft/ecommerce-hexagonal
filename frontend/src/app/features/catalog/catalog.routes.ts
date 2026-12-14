import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { ProductDetailPage } from './product-detail-page';
import { ProductFormPage } from './product-form-page';
import { ProductListPage } from './product-list-page';

/**
 * The catalog, under `/products`. Searching and reading are public, as in the API; creating
 * and editing are for `ADMIN`. `new` goes before `:id` so it is not read as an id.
 */
const catalogRoutes: Routes = [
  {
    path: '',
    providers: [provideSpanishPaginator()],
    children: [
      { path: '', component: ProductListPage, title: 'Productos · E-commerce' },
      {
        path: 'new',
        canMatch: [roleGuard('ADMIN')],
        component: ProductFormPage,
        title: 'Nuevo producto · E-commerce',
      },
      {
        // Without a component, so its children read `:id` from it.
        path: ':id',
        children: [
          { path: '', component: ProductDetailPage, title: 'Producto · E-commerce' },
          {
            path: 'edit',
            canMatch: [roleGuard('ADMIN')],
            component: ProductFormPage,
            title: 'Editar producto · E-commerce',
          },
        ],
      },
    ],
  },
];

export default catalogRoutes;
