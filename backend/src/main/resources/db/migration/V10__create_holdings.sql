-- Posición actual de cada cartera en cada instrumento; es una proyección de las operaciones y una fila con 0 participaciones no existe
create table holdings (
    id            bigint generated always as identity primary key,
    portfolio_id  bigint        not null,
    instrument_id bigint        not null,
    shares        numeric(19,6) not null,
    constraint fk_holdings_portfolio foreign key (portfolio_id) references portfolios (id) on delete cascade,
    constraint fk_holdings_instrument foreign key (instrument_id) references instruments (id),
    constraint uq_holdings_portfolio_instrument unique (portfolio_id, instrument_id),
    constraint ck_holdings_shares_positive check (shares > 0)
);
