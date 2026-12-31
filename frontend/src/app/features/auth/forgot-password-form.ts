import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';

// Ventana del login para pedir el enlace de recuperación; recibe el correo ya escrito
@Component({
  selector: 'app-forgot-password-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './forgot-password-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class ForgotPasswordForm {
  private readonly auth = inject(AuthService);
  private readonly transloco = inject(TranslocoService);

  protected readonly sending = signal(false);
  protected readonly sent = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    email: new FormControl(inject<string>(MAT_DIALOG_DATA), {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(254)],
    }),
  });

  // Pide el correo en el idioma activo; el aviso es el mismo exista o no la cuenta
  protected submit(): void {
    if (this.form.invalid || this.sending()) {
      this.form.markAllAsTouched();
      return;
    }
    this.sending.set(true);
    this.errorCode.set(null);
    this.auth.requestPasswordReset(this.form.getRawValue().email, this.transloco.getActiveLang()).subscribe({
      next: () => this.sent.set(true),
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.sending.set(false);
      },
    });
  }
}
