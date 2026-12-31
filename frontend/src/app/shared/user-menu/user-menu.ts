import { Component, inject, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatMenuModule } from '@angular/material/menu';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '../../core/auth/auth.service';
import { filter, map } from 'rxjs';
import { LanguageService } from '../../core/i18n/language.service';
import { Icon } from '../icon/icon';
import { UserAvatar } from '../user-avatar/user-avatar';

// Botón de perfil de la barra superior con su desplegable: perfil, alertas y cerrar sesión
@Component({
  selector: 'app-user-menu',
  imports: [Icon, MatButtonModule, MatDividerModule, MatMenuModule, RouterLink, TranslocoDirective, UserAvatar],
  templateUrl: './user-menu.html',
  styleUrl: './user-menu.scss',
})
export class UserMenu {
  protected readonly auth = inject(AuthService);
  protected readonly language = inject(LanguageService);
  // Dónde está el botón: cabecera de escritorio o barra flotante de móvil
  readonly placement = input<'bar' | 'nav'>('bar');
  private readonly router = inject(Router);

  // El botón de la barra se marca en las pantallas que salen de su menú
  protected readonly inSection = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map((event) => /^\/(profile|alerts)/.test(event.urlAfterRedirects)),
    ),
    { initialValue: /^\/(profile|alerts)/.test(this.router.url) },
  );

  // Cierra la sesión y lleva al login
  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
