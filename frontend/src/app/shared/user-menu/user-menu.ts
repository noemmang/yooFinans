import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatMenuModule } from '@angular/material/menu';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '../../core/auth/auth.service';
import { UserAvatar } from '../user-avatar/user-avatar';

// Botón de perfil de la barra superior con su desplegable: perfil, alertas y cerrar sesión
@Component({
  selector: 'app-user-menu',
  imports: [MatButtonModule, MatDividerModule, MatMenuModule, RouterLink, TranslocoDirective, UserAvatar],
  templateUrl: './user-menu.html',
  styleUrl: './user-menu.scss',
})
export class UserMenu {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  // Cierra la sesión y lleva al login
  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
