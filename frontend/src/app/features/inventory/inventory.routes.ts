import { Routes } from '@angular/router';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { InventoryPage } from './inventory-page';

/** The inventory, under `/inventory`. `app.routes.ts` loads it lazily and only for `ADMIN`. */
const inventoryRoutes: Routes = [
  {
    path: '',
    providers: [provideSpanishPaginator()],
    component: InventoryPage,
    title: 'Inventario · E-commerce',
  },
];

export default inventoryRoutes;
