import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';
import { ForgotPasswordForm } from './forgot-password-form';

// Pantalla de login y de registro: es la misma, y la ruta indica el modo con data.mode ('login' o 'register')
@Component({
  selector: 'app-auth-page',
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './auth-page.html',
  styleUrl: './auth-page.scss',
})
export class AuthPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);

  private readonly route = inject(ActivatedRoute).snapshot;
  protected readonly isRegister = this.route.data['mode'] === 'register';

  // Pantalla privada desde la que se llegó, para volver a ella al entrar
  protected readonly returnUrl: string | null = this.route.queryParamMap.get('returnUrl');
  protected readonly submitting = signal(false);

  // Código de error de la API del último intento; el texto lo pone Transloco
  protected readonly errorCode = signal<string | null>(null);

  // En el registro la contraseña exige 8 caracteres como mínimo (igual que la API); en el login no se comprueba
  protected readonly form = new FormGroup({
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(254)],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(72), ...(this.isRegister ? [Validators.minLength(8)] : [])],
    }),
  });

  // Abre la ventana de recuperación con el correo que ya se haya escrito
  protected openForgotPassword(): void {
    this.dialog.open(ForgotPasswordForm, {
      data: this.form.controls.email.value,
      width: '480px',
      maxWidth: '94vw',
      maxHeight: '96vh',
    });
  }

  // Envía el formulario: registra o entra y, si va bien, lleva a la pantalla pedida o a las carteras; si no, muestra el código de error
  protected submit(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.submitting.set(true);
    this.errorCode.set(null);
    const request = this.isRegister ? this.auth.register(email, password) : this.auth.login(email, password);
    request.subscribe({
      next: () => void this.router.navigateByUrl(this.returnUrl ?? '/portfolios'),
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.submitting.set(false);
      },
    });
  }
}