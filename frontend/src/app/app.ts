import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatTabsModule } from '@angular/material/tabs';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from './core/auth/auth.service';
import { LanguageService } from './core/i18n/language.service';
import { UserAvatar } from './shared/user-avatar/user-avatar';

// Componente raíz: barra superior (idioma y sesión), pestañas de navegación y la pantalla de la ruta activa
@Component({
  selector: 'app-root',
  imports: [
    MatButtonModule,
    MatTabsModule,
    MatToolbarModule,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    TranslocoDirective,
    UserAvatar,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly language = inject(LanguageService);
  private readonly router = inject(Router);

  // Cierra la sesión y lleva al login
  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}