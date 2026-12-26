import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';

// Ventana para borrar la cuenta: pide la contraseña y después la confirmación común
@Component({
  selector: 'app-delete-account-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './delete-account-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class DeleteAccountForm {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly dialogRef = inject(MatDialogRef);

  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    password: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(72)] }),
  });

  // Pide confirmación antes de borrar
  protected submit(): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    confirmDelete(this.dialog, {
      title: 'account.deleteTitle',
      message: 'account.deleteMessage',
      confirm: 'account.delete',
    }).subscribe(() => this.delete());
  }

  // Borra la cuenta y lleva al registro
  private delete(): void {
    this.saving.set(true);
    this.dialogRef.disableClose = true;
    this.errorCode.set(null);
    this.auth.deleteAccount(this.form.controls.password.value).subscribe({
      next: () => {
        this.dialogRef.close();
        void this.router.navigateByUrl('/register');
      },
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
        this.dialogRef.disableClose = false;
      },
    });
  }
}
