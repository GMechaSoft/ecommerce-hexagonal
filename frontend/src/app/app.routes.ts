import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/auth/auth.guards';
import { HomePage } from './core/layout/home-page';
import { NotFoundPage } from './core/layout/not-found-page';

/** Each feature is added as a lazy route: `loadChildren: () => import(...)` (ADR 0010). */
export const routes: Routes = [
  { path: '', pathMatch: 'full', component: HomePage, title: 'Inicio · E-commerce' },
  { path: '', loadChildren: () => import('./features/auth/auth.routes') },
  { path: 'products', loadChildren: () => import('./features/catalog/catalog.routes') },
  {
    path: 'orders',
    canMatch: [authGuard],
    loadChildren: () => import('./features/orders/orders.routes'),
  },
  {
    path: 'inventory',
    canMatch: [roleGuard('ADMIN')],
    loadChildren: () => import('./features/inventory/inventory.routes'),
  },
  {
    path: 'reports',
    canMatch: [roleGuard('ADMIN')],
    loadChildren: () => import('./features/reports/reports.routes'),
  },
  {
    path: 'audit',
    canMatch: [roleGuard('ADMIN')],
    loadChildren: () => import('./features/audit/audit.routes'),
  },
  {
    path: 'users',
    canMatch: [roleGuard('ADMIN')],
    loadChildren: () => import('./features/users/users.routes'),
  },
  { path: '**', component: NotFoundPage, title: 'No encontrada · E-commerce' },
];
