-- Correcciones de la fuente: el precio sustituido se conserva con su fecha de sustitución y el vigente es el que no la tiene
alter table market_prices add column superseded_at timestamptz;

-- La unicidad por instrumento, fecha y fuente pasa a valer solo para el precio vigente
alter table market_prices drop constraint uq_market_prices_instrument_date_source;
create unique index uq_market_prices_current on market_prices (instrument_id, price_date, source) where superseded_at is null;
