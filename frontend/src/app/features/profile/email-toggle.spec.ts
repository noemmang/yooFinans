import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { EmailPreferenceApi } from '../../core/api/email-preference-api';
import { EmailToggle } from './email-toggle';

// Al pulsar el interruptor se guarda la preferencia con el idioma activo
describe('EmailToggle', () => {
  it('saves the new value', async () => {
    const update = vi.fn(() => of({ enabled: true }));
    TestBed.configureTestingModule({
      imports: [EmailToggle, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [{ provide: EmailPreferenceApi, useValue: { get: () => of({ enabled: false }), update } }],
    });
    const fixture = TestBed.createComponent(EmailToggle);
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('button').click();

    expect(update).toHaveBeenCalledWith(true, 'es');
  });
});
