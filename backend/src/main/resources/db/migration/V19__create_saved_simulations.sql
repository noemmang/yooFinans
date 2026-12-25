-- Configuraciones de simulación que guarda cada usuario; el resultado no se guarda, se recalcula al abrirlas
create table saved_simulations (
    id          bigint generated always as identity primary key,
    user_id     bigint        not null,
    name        varchar(50)   not null,
    amount      numeric(19,2) not null,
    frequency   varchar(10)   not null,
    from_date   date          not null,
    -- Vacía: hasta hoy
    to_date     date,
    fee_fixed   numeric(19,2) not null,
    fee_percent numeric(7,4)  not null,
    created_at  timestamptz   not null default now(),
    constraint fk_saved_simulations_user foreign key (user_id) references users (id) on delete cascade,
    constraint ck_saved_simulations_name check (name <> '' and name = btrim(name)),
    constraint ck_saved_simulations_amount check (amount >= 1 and amount <= 1000000),
    constraint ck_saved_simulations_frequency check (frequency in ('DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL')),
    constraint ck_saved_simulations_dates check (to_date is null or to_date >= from_date),
    constraint ck_saved_simulations_fees check (fee_fixed between 0 and 1000 and fee_percent between 0 and 10)
);

create unique index uq_saved_simulations_user_name on saved_simulations (user_id, lower(name));

-- Porcentaje de cada instrumento en los repartos A y B
create table saved_simulation_weights (
    simulation_id bigint not null,
    instrument_id bigint not null,
    percent_a     numeric(5,2),
    percent_b     numeric(5,2),
    primary key (simulation_id, instrument_id),
    constraint fk_saved_simulation_weights_simulation foreign key (simulation_id)
        references saved_simulations (id) on delete cascade,
    constraint fk_saved_simulation_weights_instrument foreign key (instrument_id) references instruments (id),
    constraint ck_saved_simulation_weights_a check (percent_a between 1 and 100),
    constraint ck_saved_simulation_weights_b check (percent_b between 1 and 100),
    constraint ck_saved_simulation_weights_any check (percent_a is not null or percent_b is not null)
);
