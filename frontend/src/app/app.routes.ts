import { Routes } from '@angular/router';
import { HomePage } from './core/layout/home-page';
import { NotFoundPage } from './core/layout/not-found-page';

/** Each feature is added as a lazy route: `loadChildren: () => import(...)` (ADR 0010). */
export const routes: Routes = [
  { path: '', pathMatch: 'full', component: HomePage, title: 'Inicio · E-commerce' },
  { path: '', loadChildren: () => import('./features/auth/auth.routes') },
  { path: '**', component: NotFoundPage, title: 'No encontrada · E-commerce' },
];
