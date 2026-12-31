import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';

// Ventana para cambiar la contraseña; si no se recuerda la actual, envía el enlace de recuperación
@Component({
  selector: 'app-change-password-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './change-password-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class ChangePasswordForm {
  private readonly auth = inject(AuthService);
  private readonly dialogRef = inject(MatDialogRef);
  private readonly transloco = inject(TranslocoService);

  protected readonly saving = signal(false);
  protected readonly done = signal(false);
  protected readonly linkSent = signal(false);
  protected readonly mismatch = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    current: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(72)] }),
    next: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72)],
    }),
    repeat: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  // Envía el enlace de recuperación al correo de la cuenta
  protected sendResetLink(): void {
    const email = this.auth.user()?.email;
    if (!email || this.saving()) {
      return;
    }
    this.saving.set(true);
    this.errorCode.set(null);
    this.auth.requestPasswordReset(email, this.transloco.getActiveLang()).subscribe({
      next: () => this.linkSent.set(true),
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
      },
    });
  }

  // Envía una sola vez y solo si las dos contraseñas nuevas coinciden
  protected submit(): void {
    const { current, next, repeat } = this.form.getRawValue();
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.mismatch.set(next !== repeat);
    if (next !== repeat) {
      return;
    }
    this.saving.set(true);
    this.dialogRef.disableClose = true;
    this.errorCode.set(null);
    this.auth.changePassword(current, next).subscribe({
      next: () => {
        this.done.set(true);
        this.dialogRef.disableClose = false;
      },
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
        this.dialogRef.disableClose = false;
      },
    });
  }
}
