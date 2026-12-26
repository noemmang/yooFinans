import { Component, computed, effect, inject, input } from '@angular/core';
import { AbstractControl, FormControl, ReactiveFormsModule, ValidatorFn } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { DateAdapter, provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../core/i18n/language.service';

// Convierte yyyy-MM-dd en fecha local, sin desfases de zona horaria
const toDate = (iso: string): Date => new Date(`${iso}T00:00:00`);
const toIso = (date: Date): string =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;

interface CalendarData {
  value: string;
  min?: string;
  max?: string;
  days?: ReadonlySet<string>;
}

// Calendario en ventana emergente; devuelve el día elegido como yyyy-MM-dd
@Component({
  selector: 'app-calendar-dialog',
  imports: [MatButtonModule, MatDatepickerModule, MatDialogModule, TranslocoDirective],
  providers: [provideNativeDateAdapter()],
  template: `
    <ng-container *transloco="let t">
      <mat-dialog-content>
        <mat-calendar
          [startAt]="start"
          [selected]="selected"
          [minDate]="min"
          [maxDate]="max"
          [dateFilter]="allowed"
          (selectedChange)="pick($event)"
        />
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>{{ t('dialog.close') }}</button>
      </mat-dialog-actions>
    </ng-container>
  `,
})
export class CalendarDialog {
  private readonly data = inject<CalendarData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef);
  protected readonly min = this.data.min ? toDate(this.data.min) : null;
  protected readonly max = this.data.max ? toDate(this.data.max) : null;
  protected readonly selected = this.data.value ? toDate(this.data.value) : null;
  protected readonly start = this.selected ?? this.max ?? new Date();
  protected readonly allowed = (date: Date | null) => !this.data.days || (!!date && this.data.days.has(toIso(date)));

  constructor() {
    inject<DateAdapter<Date>>(DateAdapter).setLocale(inject(LanguageService).current());
  }

  protected pick(date: Date | null): void {
    if (date) {
      this.ref.close(toIso(date));
    }
  }
}

// Campo de fecha: se escribe a mano o se elige en el calendario, siempre dentro de los límites con datos
@Component({
  selector: 'app-date-field',
  imports: [MatButtonModule, MatFormFieldModule, MatInputModule, ReactiveFormsModule, TranslocoDirective],
  template: `
    <mat-form-field *transloco="let t">
      <mat-label>{{ label() }}</mat-label>
      <input matInput type="date" [formControl]="control()" [min]="min() ?? ''" [max]="max() ?? ''" />
      <button mat-icon-button matSuffix type="button" [attr.aria-label]="t('date.open')" (click)="open()">
        <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
          <rect x="3" y="5" width="18" height="16" rx="2" />
          <path d="M3 10h18M8 3v4M16 3v4" />
        </svg>
      </button>
      @if (hint()) {
        <mat-hint>{{ hint() }}</mat-hint>
      }
      <mat-error>
        @if (control().hasError('required')) {
          {{ t('validation.required') }}
        } @else if (control().hasError('dateMin')) {
          {{ t('date.min', { date: format(min()) }) }}
        } @else if (control().hasError('dateMax')) {
          {{ t('date.max', { date: format(max()) }) }}
        } @else {
          {{ t('date.closed') }}
        }
      </mat-error>
    </mat-form-field>
  `,
  styles: `
    :host, mat-form-field { display: block; width: 100%; }
    /* Evita dos iconos de calendario: queda solo el de la app */
    input::-webkit-calendar-picker-indicator { display: none; }
  `,
})
export class DateField {
  readonly control = input.required<FormControl<string>>();
  readonly label = input.required<string>();
  readonly hint = input('');
  readonly min = input<string>();
  readonly max = input<string>();
  // Si se indica, solo esos días son válidos (sesiones con precio)
  readonly days = input<ReadonlySet<string>>();

  private readonly dialog = inject(MatDialog);
  private readonly language = inject(LanguageService);
  private readonly format_ = computed(
    () => new Intl.DateTimeFormat(this.language.current(), { dateStyle: 'medium' }),
  );

  constructor() {
    // Añade al control la validación de límites y la rehace cuando cambian
    effect((onCleanup) => {
      const control = this.control();
      const [min, max, days] = [this.min(), this.max(), this.days()];
      const validator: ValidatorFn = ({ value }: AbstractControl<string>) => {
        if (!value) return null;
        if (min && value < min) return { dateMin: true };
        if (max && value > max) return { dateMax: true };
        return days && !days.has(value) ? { dateClosed: true } : null;
      };
      control.addValidators(validator);
      control.updateValueAndValidity();
      // Un valor fuera de rango se avisa aunque el campo no se haya tocado
      if (control.value && control.invalid) control.markAsTouched();
      onCleanup(() => control.removeValidators(validator));
    });
  }

  protected format(iso: string | undefined): string {
    return iso ? this.format_().format(toDate(iso)) : '';
  }

  protected open(): void {
    const data: CalendarData = { value: this.control().value, min: this.min(), max: this.max(), days: this.days() };
    this.dialog
      .open(CalendarDialog, { data, width: '340px', maxWidth: '94vw' })
      .afterClosed()
      .subscribe((value?: string) => {
        if (value) {
          this.control().setValue(value);
          this.control().markAsDirty();
          this.control().markAsTouched();
        }
      });
  }
}
