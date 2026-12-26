// Datos fijos de cada instrumento, copiados de su gestora o de fichas públicas (consultados el 26 dic 2026)
export interface InstrumentFacts {
  holdings?: number;
  unit: 'companies' | 'bonds';
  // Fecha a la que corresponde el número de posiciones
  asOf?: string;
  replication?: 'full' | 'sampled';
  ter?: number;
  source: string;
}

const ishares = 'https://www.ishares.com/uk/individual/en/products/';

// Un dato sin fuente fiable se omite: nunca se rellena
export const INSTRUMENT_FACTS: Record<string, InstrumentFacts> = {
  IE00B5BMR087: { holdings: 504, unit: 'companies', asOf: '2026-12-03', replication: 'full', ter: 0.07, source: `${ishares}253743/` },
  IE00B4L5Y983: { holdings: 1213, unit: 'companies', asOf: '2026-12-16', replication: 'sampled', ter: 0.2, source: 'https://www.blackrock.com/uk/individual/products/251882/ishares-msci-world-ucits-etf' },
  IE00BKM4GZ66: { holdings: 2814, unit: 'companies', asOf: '2026-12-16', replication: 'full', ter: 0.18, source: `${ishares}264659` },
  IE00BG47KH54: { holdings: 12751, unit: 'bonds', asOf: '2026-11-30', replication: 'sampled', ter: 0.08, source: 'https://www.nl.vanguard/professional/product/etf/bond/9443/global-aggregate-bond-ucits' },
  IE000PLCL3C9: { holdings: 15182, unit: 'bonds', asOf: '2026-09-30', replication: 'sampled', ter: 0.25, source: 'https://www.blackrock.com/ae/intermediaries/literature/fact-sheet/cemd-ishares-global-corp-bond-ucits-etf-fund-fact-sheet-en-ae.pdf' },
  IE000WV38GP5: { unit: 'bonds', replication: 'sampled', ter: 0.09, source: 'https://finanzen.net/etf/ishares-govt-bond-0-1yr-etf-ie000wv38gp5' },
  IE00B03HCZ61: { holdings: 1261, unit: 'companies', asOf: '2026-10-31', replication: 'full', source: 'https://www.vanguard.co.uk/professional/product/mf/equity/9932/global-stock-index-fund-investor-eur-acc' },
  IE0032126645: { holdings: 504, unit: 'companies', asOf: '2026-02-28', source: 'https://www.vanguard.co.uk/professional/product/fund/equity/9834/IE0032126645' },
};
