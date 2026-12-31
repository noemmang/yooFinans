import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable, filter } from 'rxjs';
import { MarketInstrument } from '../../core/api/api.models';

interface CompareData {
  instruments: MarketInstrument[];
  selected: number[];
}

// Ventana para elegir los 2 o 3 instrumentos que se comparan; devuelve sus ids en el orden elegido
@Component({
  selector: 'app-compare-form',
  imports: [MatButtonModule, MatCheckboxModule, MatDialogModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <h2 mat-dialog-title>{{ t('compare.choose') }}</h2>
      <mat-dialog-content>
        @for (i of data.instruments; track i.instrumentId) {
          <mat-checkbox
            [checked]="selected().includes(i.instrumentId)"
            [disabled]="selected().length === 3 && !selected().includes(i.instrumentId)"
            (change)="toggle(i.instrumentId)"
          >
            {{ i.name }} <small>{{ i.ticker }}, {{ t('market.types.' + i.instrumentType) }}</small>
          </mat-checkbox>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>{{ t('dialog.close') }}</button>
        <button mat-flat-button type="button" [disabled]="selected().length < 2" (click)="submit()">
          {{ t('compare.submit') }}
        </button>
      </mat-dialog-actions>
    </ng-container>
  `,
  styles: `
    /* La casilla queda alineada con el título: Material le añade 11px propios */
    mat-dialog-content {
      padding-inline: 13px 16px;
      border-block: 1px solid var(--mat-sys-outline-variant);
    }

    mat-checkbox {
      display: block;
      padding-block: 4px;
      overflow-wrap: anywhere;
    }

    small {
      display: block;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class CompareForm {
  protected readonly data = inject<CompareData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef);
  protected readonly selected = signal<number[]>(this.data.selected);

  protected toggle(id: number): void {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((other) => other !== id) : [...ids, id]));
  }

  protected submit(): void {
    this.dialogRef.close(this.selected());
  }
}

// Abre la ventana y emite solo si se pide comparar
export function openCompareForm(
  dialog: MatDialog,
  instruments: MarketInstrument[],
  selected: number[] = [],
): Observable<number[]> {
  return dialog
    .open(CompareForm, { data: { instruments, selected }, width: '520px', maxWidth: '94vw', maxHeight: '96vh' })
    .afterClosed()
    .pipe(filter((ids): ids is number[] => !!ids));
}
