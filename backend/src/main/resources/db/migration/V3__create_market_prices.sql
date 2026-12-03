-- Precios diarios de cierre de cada instrumento, tal como los entrega la fuente
create table market_prices (
    id                 bigint generated always as identity primary key,
    instrument_id      bigint        not null,
    -- Fecha de la sesión a la que corresponde el precio
    price_date         date          not null,
    -- Precio de cierre en la divisa del instrumento
    close_price        numeric(19,6) not null,
    currency           char(3)       not null,
    -- Fuente que entregó el dato (por ejemplo ALPHA_VANTAGE)
    source             varchar(50)   not null,
    -- VALID, o SUSPECT si el salto respecto al día anterior es anormal
    validation_status  varchar(20)   not null,
    -- Fecha y hora de descarga
    downloaded_at      timestamptz   not null default now(),
    constraint fk_market_prices_instrument foreign key (instrument_id) references instruments (id),
    constraint uq_market_prices_instrument_date_source unique (instrument_id, price_date, source),
    constraint ck_market_prices_close_positive check (close_price > 0),
    constraint ck_market_prices_status check (validation_status in ('VALID', 'SUSPECT'))
);
