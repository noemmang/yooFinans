-- Planes periódicos: compra de un importe fijo de un instrumento cada cierto número de semanas o meses
create table investment_plans (
    id             bigint generated always as identity primary key,
    portfolio_id   bigint        not null,
    instrument_id  bigint        not null,
    amount         numeric(19,2) not null,
    frequency      varchar(10)   not null,
    every_count    integer       not null,
    start_date     date          not null,
    -- Periodos ya resueltos (comprados u omitidos); con él se calcula la fecha del siguiente
    executions     integer       not null,
    constraint fk_investment_plans_portfolio foreign key (portfolio_id) references portfolios (id) on delete cascade,
    constraint fk_investment_plans_instrument foreign key (instrument_id) references instruments (id),
    constraint ck_investment_plans_amount check (amount >= 1 and amount <= 10000000),
    constraint ck_investment_plans_frequency check (frequency in ('WEEKS', 'MONTHS')),
    constraint ck_investment_plans_every check (every_count between 1 and 52),
    constraint ck_investment_plans_executions check (executions >= 0)
);

create index ix_investment_plans_portfolio on investment_plans (portfolio_id);
