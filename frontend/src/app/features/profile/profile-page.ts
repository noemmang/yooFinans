import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { resizeToAvatar } from '../../core/profile/avatar-image';
import { UserAvatar } from '../../shared/user-avatar/user-avatar';
import { ChangePasswordForm } from './change-password-form';
import { DeleteAccountForm } from './delete-account-form';
import { EmailToggle } from './email-toggle';

// Pantalla de perfil: nombre de usuario y foto (se reduce en el navegador y se guarda como texto en la base de datos)
@Component({
  selector: 'app-profile-page',
  imports: [
    EmailToggle,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
    UserAvatar,
  ],
  templateUrl: './profile-page.html',
  styleUrl: './profile-page.scss',
})
export class ProfilePage {
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly user = this.auth.user;
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
  protected readonly imageError = signal(false);

  // Código de error de la API del último guardado; el texto lo pone Transloco
  protected readonly errorCode = signal<string | null>(null);

  // Foto elegida y aún sin guardar: undefined = sin cambios, null = quitarla, texto = foto nueva
  private readonly avatarChange = signal<string | null | undefined>(undefined);

  // Foto que se muestra y se guardará: la elegida o, si no se ha tocado, la del usuario
  protected readonly avatar = computed(() => {
    const change = this.avatarChange();
    return change === undefined ? (this.user()?.avatar ?? null) : change;
  });

  // Nombre para la inicial del avatar: el nombre de usuario, o el correo si todavía no tiene
  protected readonly displayName = computed(() => this.user()?.username ?? this.user()?.email ?? '');

  // Mismas reglas que la API: de 3 a 30 letras, números, punto, guion o guion bajo
  protected readonly form = new FormGroup({
    username: new FormControl(this.auth.user()?.username ?? '', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^[A-Za-z0-9_.-]{3,30}$/)],
    }),
  });

  // Reduce la imagen elegida a un JPEG pequeño y la deja como foto pendiente de guardar; si no es una imagen válida avisa
  protected async onFileSelected(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    // Se vacía el input para poder elegir de nuevo el mismo fichero
    input.value = '';
    if (!file) {
      return;
    }
    this.imageError.set(false);
    this.saved.set(false);
    try {
      this.avatarChange.set(await resizeToAvatar(file));
    } catch {
      this.imageError.set(true);
    }
  }

  protected openChangePassword(): void {
    this.dialog.open(ChangePasswordForm, { width: '480px', maxWidth: '94vw', maxHeight: '96vh' });
  }

  protected openDeleteAccount(): void {
    this.dialog.open(DeleteAccountForm, { width: '480px', maxWidth: '94vw', maxHeight: '96vh' });
  }

  // Deja la foto pendiente de quitar
  protected confirmRemoveAvatar(): void {
    confirmDelete(this.dialog, {
      title: 'profile.removeTitle',
      message: 'profile.removeMessage',
      confirm: 'profile.removePhoto',
    }).subscribe(() => this.removeAvatar());
  }

  protected removeAvatar(): void {
    this.avatarChange.set(null);
    this.imageError.set(false);
    this.saved.set(false);
  }

  // Guarda nombre y foto; si va bien lo avisa y si no muestra el código de error (sin usuario cargado no guarda, para no borrar la foto)
  protected save(): void {
    if (this.form.invalid || this.saving() || !this.user()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.saved.set(false);
    this.errorCode.set(null);
    this.auth.updateProfile({ username: this.form.controls.username.value, avatar: this.avatar() }).subscribe({
      next: () => {
        this.avatarChange.set(undefined);
        this.saved.set(true);
        this.saving.set(false);
      },
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
      },
    });
  }
}
