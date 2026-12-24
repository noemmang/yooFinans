import { Component, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { AlertsApi } from '../../core/api/alerts-api';
import { errorCodeOf } from '../../core/api/api-error';
import { Instrument, PriceAlert } from '../../core/api/api.models';
import { maxDecimals } from '../portfolio-detail/decimals';

// Formulario de una alerta nueva, con los mismos límites que la API
@Component({
  selector: 'app-alert-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './alert-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class AlertForm {
  readonly instruments = input.required<Instrument[]>();
  readonly created = output<void>();

  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(AlertsApi);
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    instrumentId: new FormControl<number | null>(null, Validators.required),
    direction: new FormControl<PriceAlert['direction']>('BELOW', { nonNullable: true }),
    targetPrice: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(1_000_000),
      maxDecimals(6),
    ]),
  });

  // Mientras se envía no se admite otro envío ni se puede cerrar la ventana
  protected submit(): void {
    const { instrumentId, direction, targetPrice } = this.form.getRawValue();
    if (this.saving() || this.form.invalid || instrumentId === null || targetPrice === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.lock(true);
    this.errorCode.set(null);
    this.api.create({ instrumentId, direction, targetPrice }).subscribe({
      next: () => {
        this.lock(false);
        this.created.emit();
        this.dialogRef?.close();
      },
      error: (error: unknown) => {
        this.lock(false);
        const code = errorCodeOf(error);
        this.errorCode.set(code);
        // Sin respuesta clara la alerta pudo crearse: se recarga la lista para comprobarlo
        if (code === 'UNKNOWN') {
          this.created.emit();
        }
      },
    });
  }

  private lock(saving: boolean): void {
    this.saving.set(saving);
    if (this.dialogRef) {
      this.dialogRef.disableClose = saving;
    }
  }
}
