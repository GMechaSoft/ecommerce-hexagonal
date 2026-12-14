import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/** The three reports as tabs; each one is a route, so it can be linked and reloaded. */
@Component({
  selector: 'app-reports-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatTabsModule, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <header class="page-header">
      <h1>Reportes</h1>
    </header>
    <nav mat-tab-nav-bar [tabPanel]="panel" aria-label="Reportes">
      @for (tab of tabs; track tab.path) {
        <a
          mat-tab-link
          [routerLink]="tab.path"
          routerLinkActive
          #active="routerLinkActive"
          [active]="active.isActive"
        >
          {{ tab.label }}
        </a>
      }
    </nav>
    <mat-tab-nav-panel #panel>
      <router-outlet />
    </mat-tab-nav-panel>
  `,
  styleUrl: './reports.scss',
})
export class ReportsPage {
  protected readonly tabs = [
    { path: 'active-products', label: 'Productos activos' },
    { path: 'top-products', label: 'Más vendidos' },
    { path: 'top-customers', label: 'Clientes frecuentes' },
  ];
}
