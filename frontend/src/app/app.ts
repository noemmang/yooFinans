import { Component, effect, inject, untracked } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatTabsModule } from '@angular/material/tabs';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NotificationsApi } from './core/api/notifications-api';
import { AuthService } from './core/auth/auth.service';
import { LanguageService } from './core/i18n/language.service';
import { NotificationBell } from './shared/notification-bell/notification-bell';
import { UserMenu } from './shared/user-menu/user-menu';

// Componente raíz: barra superior (idioma, campana y perfil), pestañas de navegación y la pantalla de la ruta activa
@Component({
  selector: 'app-root',
  imports: [
    MatButtonModule,
    MatTabsModule,
    MatToolbarModule,
    NotificationBell,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    TranslocoDirective,
    UserMenu,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly language = inject(LanguageService);
  private readonly notifications = inject(NotificationsApi);

  // Al haber sesión vigila los avisos sin leer; al cerrarla los olvida
  constructor() {
    effect(() => {
      const authenticated = this.auth.isAuthenticated();
      untracked(() => (authenticated ? this.notifications.start() : this.notifications.clear()));
    });
  }
}
