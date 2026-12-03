-- Alta inicial de los dos ETF de iShares (acumulación) en Xetra, cotizados en euros
insert into instruments (name, isin, ticker, instrument_type, tracked_index, exchange_mic, currency, issuer)
values
    ('iShares Core S&P 500 UCITS ETF USD (Acc)',   'IE00B5BMR087', 'SXR8', 'ETF', 'S&P 500',    'XETR', 'EUR', 'iShares'),
    ('iShares Core MSCI World UCITS ETF USD (Acc)', 'IE00B4L5Y983', 'EUNL', 'ETF', 'MSCI World', 'XETR', 'EUR', 'iShares');