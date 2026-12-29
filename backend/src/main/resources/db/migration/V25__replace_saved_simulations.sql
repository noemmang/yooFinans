-- Las simulaciones históricas guardadas no sirven para las nuevas: se borran sus tablas
drop table saved_simulation_weights;
drop table saved_simulations;

-- Datos de cada simulación guardada como JSON, porque cambian según el tipo; el resultado no se guarda
create table saved_simulations (
    id              bigint generated always as identity primary key,
    user_id         bigint        not null,
    name            varchar(50)   not null,
    simulation_type varchar(20)   not null,
    input           varchar(2000) not null,
    created_at      timestamptz   not null default now(),
    constraint fk_saved_simulations_user foreign key (user_id) references users (id) on delete cascade,
    constraint ck_saved_simulations_name check (name <> '' and name = btrim(name)),
    constraint ck_saved_simulations_type check (simulation_type in ('RETIREMENT', 'COMPOUND', 'HOME', 'GOAL')),
    constraint ck_saved_simulations_input check (input is json object)
);

create unique index uq_saved_simulations_user_name on saved_simulations (user_id, lower(name));
