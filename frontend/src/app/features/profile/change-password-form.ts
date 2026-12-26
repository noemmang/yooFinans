import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';

// Ventana para cambiar la contraseña; la nueva se repite porque no hay recuperación por correo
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

  protected readonly saving = signal(false);
  protected readonly done = signal(false);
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
