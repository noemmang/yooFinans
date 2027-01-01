import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { SavedSimulation } from '../../core/api/api.models';
import { SimulationsApi } from '../../core/api/simulations-api';

// Formulario para cambiar el nombre de una simulación guardada, en una ventana emergente que se cierra al guardar
@Component({
  selector: 'app-rename-simulation-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './rename-simulation-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class RenameSimulationForm implements OnInit {
  readonly simulation = input.required<SavedSimulation>();
  readonly renamed = output<void>();

  // Solo existe dentro de una ventana emergente; mientras se envía no se puede cerrar
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(SimulationsApi);
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  // Mismas reglas que la API: nombre de 1 a 50 caracteres
  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(50)],
    }),
  });

  // Parte del nombre actual
  ngOnInit(): void {
    this.form.reset({ name: this.simulation().name });
  }

  // Guarda una sola vez; si va bien avisa y cierra la ventana, y si no muestra el código de error
  protected save(): void {
    const { name } = this.form.getRawValue();
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.lockDialog(true);
    this.errorCode.set(null);
    this.api.rename(this.simulation().id, name.trim()).subscribe({
      next: () => {
        this.renamed.emit();
        this.dialogRef?.close();
      },
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
        this.lockDialog(false);
      },
    });
  }

  // Impide cerrar la ventana con Escape o pulsando fuera mientras hay un envío en curso
  private lockDialog(locked: boolean): void {
    if (this.dialogRef) {
      this.dialogRef.disableClose = locked;
    }
  }
}
