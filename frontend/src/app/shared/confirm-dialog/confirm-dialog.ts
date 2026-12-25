import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule } from '@angular/material/dialog';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable, filter, map } from 'rxjs';

// Claves de Transloco del título, el mensaje y el botón que borra, con sus parámetros
export interface ConfirmData {
  title: string;
  message: string;
  confirm: string;
  params?: Record<string, string | number>;
}

// Ventana que pide confirmación antes de borrar algo; el foco empieza en Cancelar
@Component({
  selector: 'app-confirm-dialog',
  imports: [MatButtonModule, MatDialogModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <h2 mat-dialog-title>{{ t(data.title, data.params) }}</h2>
      <mat-dialog-content>
        <p>{{ t(data.message, data.params) }}</p>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" cdkFocusInitial [mat-dialog-close]="false">{{ t('confirm.cancel') }}</button>
        <button mat-flat-button type="button" class="danger" [mat-dialog-close]="true">{{ t(data.confirm) }}</button>
      </mat-dialog-actions>
    </ng-container>
  `,
  styles: `
    p {
      margin: 0;
      overflow-wrap: anywhere;
    }

    .danger {
      background: var(--mat-sys-tertiary);
      color: var(--mat-sys-on-tertiary);
    }
  `,
})
export class ConfirmDialog {
  protected readonly data = inject<ConfirmData>(MAT_DIALOG_DATA);
}

// Abre la confirmación y emite una vez solo si se acepta; cancelar, Escape o pulsar fuera no emiten
export function confirmDelete(dialog: MatDialog, data: ConfirmData): Observable<void> {
  return dialog
    .open(ConfirmDialog, { data, width: '440px', maxWidth: '94vw' })
    .afterClosed()
    .pipe(
      filter((accepted) => accepted === true),
      map(() => undefined),
    );
}
