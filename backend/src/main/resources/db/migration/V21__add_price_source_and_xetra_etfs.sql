-- Fuente de precios por instrumento y alta de cuatro ETF de Xetra que se sirven con EODHD
alter table instruments add column price_source varchar(20);

insert into instruments (name, isin, ticker, instrument_type, tracked_index, exchange_mic, currency, issuer, price_source)
values
    ('Vanguard Global Aggregate Bond UCITS ETF EUR Hedged Acc', 'IE00BG47KH54', 'VAGF', 'ETF', 'Bloomberg Global Aggregate', 'XETR', 'EUR', 'Vanguard', 'EODHD'),
    ('iShares Global Corporate Bond UCITS ETF EUR Hedged (Acc)', 'IE000PLCL3C9', 'CEMD', 'ETF', 'Bloomberg Global Aggregate Corporate', 'XETR', 'EUR', 'iShares', 'EODHD'),
    ('iShares EUR Govt Bond 0-1yr UCITS ETF EUR (Acc)', 'IE000WV38GP5', 'CEMK', 'ETF', 'Bloomberg Euro Short Treasury 0-12M', 'XETR', 'EUR', 'iShares', 'EODHD'),
    ('iShares Core MSCI Emerging Markets IMI UCITS ETF (Acc)', 'IE00BKM4GZ66', 'IS3N', 'ETF', 'MSCI Emerging Markets IMI', 'XETR', 'EUR', 'iShares', 'EODHD');
