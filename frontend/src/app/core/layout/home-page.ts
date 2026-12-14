import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AuthSession } from '../auth/auth-session';

@Component({
  selector: 'app-home-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>E-commerce</h1>
    @if (session.currentUser(); as user) {
      <p>Hola, {{ user.fullName }}.</p>
    } @else {
      <p>Inicia sesión para comprar.</p>
    }
  `,
})
export class HomePage {
  protected readonly session = inject(AuthSession);
}
