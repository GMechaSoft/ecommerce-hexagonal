import { Routes } from '@angular/router';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { ActiveProductsReport } from './active-products-report';
import { ReportsPage } from './reports-page';
import { TopCustomersReport } from './top-customers-report';
import { TopProductsReport } from './top-products-report';

/** The reports, under `/reports`. `app.routes.ts` loads them lazily and only for `ADMIN`. */
const reportsRoutes: Routes = [
  {
    path: '',
    component: ReportsPage,
    providers: [provideSpanishPaginator()],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'active-products' },
      {
        path: 'active-products',
        component: ActiveProductsReport,
        title: 'Productos activos · E-commerce',
      },
      { path: 'top-products', component: TopProductsReport, title: 'Más vendidos · E-commerce' },
      {
        path: 'top-customers',
        component: TopCustomersReport,
        title: 'Clientes frecuentes · E-commerce',
      },
    ],
  },
];

export default reportsRoutes;
