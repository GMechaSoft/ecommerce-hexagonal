import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, RouterLink],
  template: `
    <h1>Página no encontrada</h1>
    <p>La dirección no existe.</p>
    <a mat-button routerLink="/">Volver al inicio</a>
  `,
})
export class NotFoundPage {}
