import { Component, computed, input } from '@angular/core';

// Círculo con la foto del usuario o, si no tiene, la inicial de su nombre; tamaño pequeño (barra) o grande (perfil)
@Component({
  selector: 'app-user-avatar',
  templateUrl: './user-avatar.html',
  styleUrl: './user-avatar.scss',
  host: { '[class.large]': "size() === 'large'" },
})
export class UserAvatar {
  readonly avatar = input<string | null | undefined>(null);
  readonly name = input('');
  readonly size = input<'small' | 'large'>('small');

  // Primera letra del nombre en mayúscula, para cuando no hay foto
  protected readonly initial = computed(() => this.name().trim().charAt(0).toUpperCase());
}
