import { Component, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Instrument, InvestmentPlan } from '../../core/api/api.models';
import { PlansApi } from '../../core/api/plans-api';
import { maxDecimals } from './decimals';

// Formulario de un plan periódico nuevo, con los mismos límites que la API
@Component({
  selector: 'app-plan-form',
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
  templateUrl: './plan-form.html',
  styleUrl: './forms.scss',
})
export class PlanForm {
  readonly portfolioId = input.required<number>();
  readonly instruments = input.required<Instrument[]>();
  readonly created = output<void>();

  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(PlansApi);
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    instrumentId: new FormControl<number | null>(null, Validators.required),
    amount: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(1),
      Validators.max(10_000_000),
      maxDecimals(2),
    ]),
    every: new FormControl(1, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(52), Validators.pattern(/^\d+$/)],
    }),
    frequency: new FormControl<InvestmentPlan['frequency']>('MONTHS', { nonNullable: true }),
    startDate: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });

  // Mientras se envía no se admite otro envío ni se puede cerrar la ventana
  protected submit(): void {
    const { instrumentId, amount, every, frequency, startDate } = this.form.getRawValue();
    if (this.saving() || this.form.invalid || instrumentId === null || amount === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.lock(true);
    this.errorCode.set(null);
    this.api.create(this.portfolioId(), { instrumentId, amount, every, frequency, startDate }).subscribe({
      next: () => {
        this.lock(false);
        this.created.emit();
        this.dialogRef?.close();
      },
      error: (error: unknown) => {
        this.lock(false);
        const code = errorCodeOf(error);
        this.errorCode.set(code);
        // Sin respuesta clara el plan pudo crearse: se recargan los datos para comprobarlo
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
