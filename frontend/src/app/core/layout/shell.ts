import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthSession } from '../auth/auth-session';
import { isVisibleTo, NAV_ITEMS } from './navigation';

/** The frame of every page: top bar with the menu the current user may use, and the content. */
@Component({
  selector: 'app-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatToolbarModule, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly session = inject(AuthSession);
  protected readonly navItems = computed(() =>
    NAV_ITEMS.filter((item) => isVisibleTo(item, this.session.role())),
  );

  protected signOut(): void {
    this.session.signOut();
  }
}
