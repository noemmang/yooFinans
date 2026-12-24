import { Component, inject, signal } from '@angular/core';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { ContributionFrequency, Instrument } from '../../core/api/api.models';
import { maxDecimals } from '../portfolio-detail/decimals';
import { SimulationSetup, validWeights } from './simulation-request';

export interface SimulationFormData {
  instruments: Instrument[];
  previous?: SimulationSetup;
}

// Ventana para configurar la simulación; al enviar se cierra y devuelve los datos a la pantalla
@Component({
  selector: 'app-simulation-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './simulation-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class SimulationForm {
  protected readonly data = inject<SimulationFormData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef);
  protected readonly badWeights = signal(false);
  protected readonly frequencies: ContributionFrequency[] = ['DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL'];

  // Mismos límites que la API
  protected readonly form = new FormGroup({
    amount: this.number(this.data.previous?.amount ?? 200, 1, 1_000_000, 2),
    frequency: new FormControl<ContributionFrequency>(this.data.previous?.frequency ?? 'MONTHLY', {
      nonNullable: true,
    }),
    from: new FormControl(this.data.previous?.from ?? `${new Date().getFullYear()}-01-01`, {
      nonNullable: true,
      validators: Validators.required,
    }),
    to: new FormControl(this.data.previous?.to ?? '', { nonNullable: true }),
    feeFixed: this.number(this.data.previous?.feeFixed ?? 0, 0, 1000, 2),
    feePercent: this.number(this.data.previous?.feePercent ?? 0, 0, 10, 4),
    // De partida compara todo en el primer instrumento (A) con todo en el segundo (B)
    weights: new FormArray(
      this.data.instruments.map((instrument, i) => {
        const before = this.data.previous?.weights.find((w) => w.instrumentId === instrument.id);
        return new FormGroup({
          instrumentId: new FormControl(instrument.id, { nonNullable: true }),
          a: this.weight(before ? before.a : i === 0 ? 100 : null),
          b: this.weight(before ? before.b : i === 1 ? 100 : null),
        });
      }),
    ),
  });

  private number(value: number, min: number, max: number, decimals: number) {
    return new FormControl<number | null>(value, [
      Validators.required,
      Validators.min(min),
      Validators.max(max),
      maxDecimals(decimals),
    ]);
  }

  // Vacío o 0 significa que el instrumento no entra en ese reparto
  private weight(value: number | null) {
    return new FormControl<number | null>(value, [
      (c) => (c.value && (c.value < 1 || c.value > 100) ? { range: true } : null),
      maxDecimals(2),
    ]);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const setup = this.form.getRawValue() as SimulationSetup;
    this.badWeights.set(!validWeights(setup));
    if (!this.badWeights()) {
      this.dialogRef.close(setup);
    }
  }
}
