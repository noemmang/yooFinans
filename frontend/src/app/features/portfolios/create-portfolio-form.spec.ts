import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MatDialogRef } from '@angular/material/dialog';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it, vi } from 'vitest';
import { CreatePortfolioForm } from './create-portfolio-form';

// Cubre que la ventana no se puede cerrar mientras se envía y que se cierra al crear la cartera
describe('CreatePortfolioForm', () => {
  it('locks the dialog while saving and closes it on success', () => {
    const dialogRef = { disableClose: false, close: vi.fn() };
    TestBed.configureTestingModule({
      imports: [
        CreatePortfolioForm,
        TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } }),
      ],
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: MatDialogRef, useValue: dialogRef }],
    });
    const component = TestBed.createComponent(CreatePortfolioForm).componentInstance;
    component['form'].setValue({ name: 'Test', initialCash: 100 });

    component['create']();
    expect(dialogRef.disableClose).toBe(true);
    TestBed.inject(HttpTestingController).expectOne('/api/portfolios').flush({});
    expect(dialogRef.close).toHaveBeenCalled();
  });
});
