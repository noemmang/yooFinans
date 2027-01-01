import { Component, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatSlideToggleChange, MatSlideToggleModule } from '@angular/material/slide-toggle';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { EmailPreferenceApi } from '../../core/api/email-preference-api';

// Interruptor de los avisos por correo; se guarda al cambiarlo
@Component({
  selector: 'app-email-toggle',
  imports: [MatSlideToggleModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (preference.hasValue()) {
        <mat-slide-toggle [checked]="preference.value().enabled" [disabled]="saving()" (change)="save($event)">
          {{ t('profile.emailNotifications') }}
        </mat-slide-toggle>
      }
      @if (errorCode(); as code) {
        <p role="alert">{{ t('errors.' + code) }}</p>
      }
    </ng-container>
  `,
  styles: `
    p {
      color: var(--mat-sys-error);
    }
  `,
})
export class EmailToggle {
  private readonly api = inject(EmailPreferenceApi);
  private readonly transloco = inject(TranslocoService);

  protected readonly preference = rxResource({ stream: () => this.api.get() });
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  // Si falla, el interruptor vuelve a como estaba
  protected save({ checked, source }: MatSlideToggleChange): void {
    this.saving.set(true);
    this.errorCode.set(null);
    this.api.update(checked, this.transloco.getActiveLang()).subscribe({
      next: (preference) => {
        this.preference.set(preference);
        this.saving.set(false);
      },
      error: (error: unknown) => {
        source.checked = !checked;
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
      },
    });
  }
}
