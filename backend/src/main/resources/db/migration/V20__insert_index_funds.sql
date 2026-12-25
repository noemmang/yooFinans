-- Alta de dos fondos indexados de Vanguard (clase Investor EUR, acumulación)
-- No cotizan: la bolsa es XXXX (sin mercado) y el ticker es el ISIN, que es como los identifica la fuente
insert into instruments (name, isin, ticker, instrument_type, tracked_index, exchange_mic, currency, issuer)
values
    ('Vanguard Global Stock Index Fund EUR Acc', 'IE00B03HCZ61', 'IE00B03HCZ61', 'FUND', 'MSCI World', 'XXXX', 'EUR', 'Vanguard'),
    ('Vanguard U.S. 500 Stock Index Fund EUR Acc', 'IE0032126645', 'IE0032126645', 'FUND', 'S&P 500', 'XXXX', 'EUR', 'Vanguard');
