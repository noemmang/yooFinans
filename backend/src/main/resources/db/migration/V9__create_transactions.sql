-- Historial de compras y ventas de cada cartera; cada fila guarda el precio con el que se ejecutó y no se modifica
create table transactions (
    id               bigint generated always as identity primary key,
    portfolio_id     bigint        not null,
    instrument_id    bigint        not null,
    -- BUY o SELL
    transaction_type varchar(10)   not null,
    -- Fecha y hora en que se pidió la operación
    requested_at     timestamptz   not null default now(),
    -- Sesión cuyo cierre se usó como precio de ejecución
    execution_date   date          not null,
    -- Precio de ejecución copiado del cierre vigente ese día; una corrección posterior de la fuente no lo cambia
    price            numeric(19,6) not null,
    price_source     varchar(50)   not null,
    -- Participaciones compradas o vendidas
    shares           numeric(19,6) not null,
    -- Importe sin comisión: lo invertido en una compra, lo obtenido en una venta
    gross_amount     numeric(19,2) not null,
    fee              numeric(19,2) not null,
    currency         char(3)       not null,
    constraint fk_transactions_portfolio foreign key (portfolio_id) references portfolios (id) on delete cascade,
    constraint fk_transactions_instrument foreign key (instrument_id) references instruments (id),
    constraint ck_transactions_type check (transaction_type in ('BUY', 'SELL')),
    constraint ck_transactions_price_positive check (price > 0),
    constraint ck_transactions_shares_positive check (shares > 0),
    constraint ck_transactions_gross_amount_positive check (gross_amount > 0),
    constraint ck_transactions_fee_not_negative check (fee >= 0),
    constraint ck_transactions_currency_format check (currency ~ '^[A-Z]{3}$')
);

-- Sirve para listar el historial de una cartera, de la operación más reciente a la más antigua
create index ix_transactions_portfolio_date on transactions (portfolio_id, execution_date desc, id desc);
