import { Routes } from '@angular/router';
import { provideSpanishPaginator } from '../../shared/spanish-paginator-intl';
import { AuditPage } from './audit-page';

/** The audit log, under `/audit`. `app.routes.ts` loads it lazily and only for `ADMIN`. */
const auditRoutes: Routes = [
  {
    path: '',
    providers: [provideSpanishPaginator()],
    component: AuditPage,
    title: 'Auditoría · E-commerce',
  },
];

export default auditRoutes;
