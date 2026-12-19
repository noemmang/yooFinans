-- Carteras virtuales; cash_balance es el saldo actual y lo actualizarán las operaciones (Fase 3)
create table portfolios (
    id           bigint generated always as identity primary key,
    user_id      bigint        not null,
    name         varchar(50)   not null,
    currency     char(3)       not null,
    initial_cash numeric(19,2) not null,
    cash_balance numeric(19,2) not null,
    created_at   timestamptz   not null default now(),
    constraint fk_portfolios_user foreign key (user_id) references users (id) on delete cascade,
    constraint ck_portfolios_name_format check (name <> '' and name = btrim(name)),
    constraint ck_portfolios_currency_format check (currency ~ '^[A-Z]{3}$'),
    constraint ck_portfolios_initial_cash_range check (initial_cash > 0 and initial_cash <= 10000000),
    constraint ck_portfolios_cash_balance_not_negative check (cash_balance >= 0)
);

-- Un usuario no puede tener dos carteras con el mismo nombre, sin distinguir mayúsculas; también sirve para buscar por usuario
create unique index uq_portfolios_user_name on portfolios (user_id, lower(name));