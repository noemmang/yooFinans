import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';

// Pantalla a la que lleva el enlace del correo; el token llega tras '#' y sirve con o sin sesión
@Component({
  selector: 'app-reset-password-page',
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
  templateUrl: './reset-password-page.html',
  styleUrl: './auth-page.scss',
})
export class ResetPasswordPage {
  private readonly auth = inject(AuthService);

  private readonly token = new URLSearchParams(inject(ActivatedRoute).snapshot.fragment ?? '').get('token');
  protected readonly saving = signal(false);
  protected readonly done = signal(false);
  protected readonly mismatch = signal(false);
  // Sin token en la dirección se avisa desde el principio de que el enlace no vale
  protected readonly errorCode = signal<string | null>(this.token ? null : 'INVALID_RESET_TOKEN');

  protected readonly form = new FormGroup({
    next: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72)],
    }),
    repeat: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  // Envía solo si las dos contraseñas coinciden
  protected submit(): void {
    const { next, repeat } = this.form.getRawValue();
    if (!this.token || this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.mismatch.set(next !== repeat);
    if (next !== repeat) {
      return;
    }
    this.saving.set(true);
    this.errorCode.set(null);
    this.auth.resetPassword(this.token, next).subscribe({
      next: () => this.done.set(true),
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
      },
    });
  }
}
