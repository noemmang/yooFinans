import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../core/i18n/language.service';
import { INSTRUMENT_FACTS } from './instrument-facts';

// Explica un instrumento: en qué invierte, cuántas posiciones tiene, cómo replica y cuánto cuesta
@Component({
  selector: 'app-instrument-about',
  imports: [DatePipe, DecimalPipe, MatCardModule, TranslocoDirective],
  template: `
    @if (facts(); as f) {
      <mat-card *transloco="let t">
        <mat-card-header>
          <mat-card-title>{{ t('about.title') }}</mat-card-title>
        </mat-card-header>
        <mat-card-content>
          <p>{{ t('about.text.' + isin()) }}</p>
          <dl>
            @if (f.holdings) {
              <div>
                <dt>{{ t('about.' + f.unit) }}</dt>
                <dd>{{ f.holdings | number: '1.0-0' : language.current() }}</dd>
                <small>{{ t('about.asOf', { date: (f.asOf | date: 'mediumDate' : undefined : language.current()) }) }}</small>
              </div>
            }
            @if (f.replication) {
              <div>
                <dt>{{ t('about.replication') }}</dt>
                <dd>{{ t('about.' + f.replication) }}</dd>
                <small>{{ t('about.' + f.replication + 'Hint') }}</small>
              </div>
            }
            @if (f.ter) {
              <div>
                <dt>{{ t('about.ter') }}</dt>
                <dd>{{ f.ter | number: '1.2-2' : language.current() }} %</dd>
                <small>{{ t('about.terHint') }}</small>
              </div>
            }
            <div>
              <dt>{{ t('about.dividends') }}</dt>
              <dd>{{ t('about.accumulating') }}</dd>
              <small>{{ t('about.accumulatingHint') }}</small>
            </div>
          </dl>
          <a [href]="f.source" target="_blank" rel="noopener">{{ t('about.source') }}</a>
        </mat-card-content>
      </mat-card>
    }
  `,
  styles: `
    :host { display: block; margin-top: 16px; }
    dl { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 200px), 1fr)); gap: 16px; }
    dt, small { color: var(--mat-sys-on-surface-variant); }
    dd { margin: 4px 0; font: var(--mat-sys-title-medium); }
    a { color: var(--mat-sys-primary); }
  `,
})
export class InstrumentAbout {
  readonly isin = input.required<string>();
  protected readonly language = inject(LanguageService);
  protected readonly facts = computed(() => INSTRUMENT_FACTS[this.isin()]);
}
