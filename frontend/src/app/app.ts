import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, effect, inject, untracked } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { NotificationsApi } from './core/api/notifications-api';
import { AuthService } from './core/auth/auth.service';
import { LanguageService } from './core/i18n/language.service';
import { Viewport } from './core/layout/viewport';
import { Icon } from './shared/icon/icon';
import { Loading } from './shared/loading/loading';
import { NotificationBell } from './shared/notification-bell/notification-bell';
import { UserMenu } from './shared/user-menu/user-menu';

// Componente raíz: barra superior (idioma, campana y perfil), navegación y la pantalla de la ruta activa
@Component({
  selector: 'app-root',
  imports: [
    Icon,
    Loading,
    MatButtonModule,
    NgTemplateOutlet,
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
  protected readonly viewport = inject(Viewport);
  protected readonly language = inject(LanguageService);
  private readonly notifications = inject(NotificationsApi);
  private readonly router = inject(Router);

  // Una pantalla privada espera a la sesión: mientras, el indicador ocupa solo el contenido
  protected readonly waitingSession = computed(() => this.auth.restoring() && this.router.currentNavigation() !== null);

  // Al haber sesión vigila los avisos sin leer; al cerrarla los olvida
  constructor() {
    effect(() => {
      const authenticated = this.auth.isAuthenticated();
      untracked(() => (authenticated ? this.notifications.start() : this.notifications.clear()));
    });
  }
}
