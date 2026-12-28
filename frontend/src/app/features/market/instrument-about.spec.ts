import { describe, expect, it } from 'vitest';
import en from '../../../../public/i18n/en.json';
import es from '../../../../public/i18n/es.json';
import { INSTRUMENT_FACTS } from './instrument-facts';

// Evita que la ficha vuelva a mostrar claves: cada instrumento con datos necesita su texto en los dos idiomas
describe('InstrumentAbout texts', () => {
  it.each([es, en])('has a description for every instrument and every label', (lang) => {
    expect(Object.keys(lang.about.text).sort()).toEqual(Object.keys(INSTRUMENT_FACTS).sort());
    const labels = ['title', 'companies', 'bonds', 'asOf', 'replication', 'full', 'fullHint', 'sampled', 'sampledHint',
      'ter', 'terHint', 'dividends', 'accumulating', 'accumulatingHint', 'source'];
    expect(Object.keys(lang.about)).toEqual(expect.arrayContaining(labels));
  });
});
