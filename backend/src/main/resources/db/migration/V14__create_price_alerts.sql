-- Alertas de precio de cada usuario: avisan una sola vez cuando un cierre alcanza el objetivo
create table price_alerts (
    id              bigint generated always as identity primary key,
    user_id         bigint        not null,
    instrument_id   bigint        not null,
    -- ABOVE (llega o sube de) o BELOW (llega o baja de)
    direction       varchar(10)   not null,
    target_price    numeric(19,6) not null,
    -- Primer cierre que se vigila
    watch_from      date          not null,
    -- Sesión y cierre con los que saltó; vacíos mientras está pendiente
    triggered_date  date,
    triggered_price numeric(19,6),
    seen            boolean       not null default false,
    constraint fk_price_alerts_user foreign key (user_id) references users (id) on delete cascade,
    constraint fk_price_alerts_instrument foreign key (instrument_id) references instruments (id),
    constraint ck_price_alerts_direction check (direction in ('ABOVE', 'BELOW')),
    constraint ck_price_alerts_target_positive check (target_price > 0),
    constraint ck_price_alerts_triggered_complete check ((triggered_date is null) = (triggered_price is null))
);

create index ix_price_alerts_user on price_alerts (user_id);
