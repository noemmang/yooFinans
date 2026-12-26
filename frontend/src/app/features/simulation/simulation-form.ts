import { Component, computed, effect, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { DateField } from '../../shared/date-field/date-field';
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
    DateField,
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

  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly history = rxResource({
    stream: () => forkJoin(this.data.instruments.map((i) => this.instrumentsApi.prices(i.id))),
  });
  private readonly weights = toSignal(this.form.controls.weights.valueChanges);
  protected readonly from = toSignal(this.form.controls.from.valueChanges, {
    initialValue: this.form.controls.from.value,
  });

  // Desde que todos los instrumentos elegidos tienen precio hasta el último precio guardado
  protected readonly bounds = computed(() => {
    this.weights();
    if (!this.history.hasValue()) return {};
    const rows = this.form.controls.weights.getRawValue();
    const used = this.history.value().filter((prices, i) => (rows[i].a || rows[i].b) && prices.length);
    return {
      min: used.map((p) => p[0].date).sort().at(-1),
      max: used.map((p) => p[p.length - 1].date).sort().at(-1),
    };
  });

  constructor() {
    // La fecha propuesta se adelanta al primer dato si el usuario no la ha cambiado
    effect(() => {
      const { min } = this.bounds();
      const from = this.form.controls.from;
      if (min && from.pristine && from.value < min) from.setValue(min);
    });
  }

  // El final no puede ser anterior al inicio ni al primer dato
  protected readonly toMin = computed(() => [this.bounds().min ?? '', this.from()].sort().at(-1) || undefined);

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
