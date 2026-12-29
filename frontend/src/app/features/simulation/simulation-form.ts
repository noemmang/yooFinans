import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { SimulationRequest, SimulationType } from '../../core/api/api.models';
import { maxDecimals } from '../portfolio-detail/decimals';
import { Field, FieldValue, SIMULATION_TYPES, SIMULATIONS, toRequest, typeOf, valueOf } from './simulation-types';

export interface SimulationFormData {
  previous?: SimulationRequest;
}

// Ventana de la simulación: primero se elige el tipo y después se piden sus datos; devuelve la petición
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
  styleUrls: ['../portfolio-detail/forms.scss', './simulation-form.scss'],
})
export class SimulationForm {
  private readonly data = inject<SimulationFormData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef);

  protected readonly types = SIMULATION_TYPES;
  protected readonly frequencies = ['MONTHLY', 'QUARTERLY', 'ANNUAL'];
  protected readonly type = signal<SimulationType | null>(null);
  protected readonly problem = signal<string | null>(null);
  protected form = new FormGroup<Record<string, FormControl<FieldValue>>>({});

  constructor() {
    if (this.data.previous) {
      this.choose(typeOf(this.data.previous));
    }
  }

  protected groups() {
    return SIMULATIONS[this.type()!].groups;
  }

  protected choose(type: SimulationType | null): void {
    this.problem.set(null);
    if (type) {
      const fields = SIMULATIONS[type].groups.flatMap((group) => group.fields);
      this.form = new FormGroup(Object.fromEntries(fields.map((field) => [field.key, this.control(type, field)])));
    }
    this.type.set(type);
  }

  // Los nombres de control pueden llevar punto, así que se piden por el mapa y no con get()
  protected controlOf(key: string): FormControl<FieldValue> {
    return this.form.controls[key];
  }

  protected label(key: string): string {
    return 'simulation.fields.' + key.split('.').at(-1);
  }

  private control(type: SimulationType, field: Field): FormControl<FieldValue> {
    const previous = this.data.previous;
    const value = previous && typeOf(previous) === type ? valueOf(previous, type, field.key) : field.value;
    const validators: ValidatorFn[] = [];
    if (!field.optional) validators.push(Validators.required);
    if (field.kind !== 'frequency') {
      validators.push(Validators.min(field.min), Validators.max(field.max));
      validators.push(maxDecimals(field.kind === 'integer' ? 0 : field.kind === 'money' ? 2 : 4));
    }
    return new FormControl<FieldValue>(value, validators);
  }

  protected submit(): void {
    const type = this.type();
    if (!type || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const values = this.form.getRawValue();
    this.problem.set(SIMULATIONS[type].check(values));
    if (!this.problem()) {
      this.dialogRef.close(toRequest(type, values));
    }
  }
}
