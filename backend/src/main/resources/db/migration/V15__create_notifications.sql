-- Notificaciones de cada usuario (la campana); se guardan datos, no textos: los traduce el frontend
create table notifications (
    id                bigint generated always as identity primary key,
    user_id           bigint        not null,
    notification_type varchar(20)   not null,
    -- Copia del ticker: el aviso se lee igual aunque el catálogo cambie
    ticker            varchar(20),
    portfolio_id      bigint,
    -- Sesión en la que ocurrió
    event_date        date,
    price             numeric(19,6),
    target_price      numeric(19,6),
    amount            numeric(19,2),
    purchases         integer,
    is_read           boolean       not null default false,
    created_at        timestamptz   not null default now(),
    constraint fk_notifications_user foreign key (user_id) references users (id) on delete cascade,
    constraint fk_notifications_portfolio foreign key (portfolio_id) references portfolios (id) on delete cascade,
    constraint ck_notifications_type check (notification_type in ('WELCOME', 'PRICE_ABOVE', 'PRICE_BELOW', 'PLAN_EXECUTED')),
    -- Cada tipo exige los datos que su texto necesita
    constraint ck_notifications_data check (
        case
            when notification_type in ('PRICE_ABOVE', 'PRICE_BELOW')
                then ticker is not null and event_date is not null and price is not null and target_price is not null
            when notification_type = 'PLAN_EXECUTED'
                then ticker is not null and event_date is not null and portfolio_id is not null
                    and amount is not null and purchases is not null and purchases > 0
            else true
        end)
);

create index ix_notifications_user on notifications (user_id, id desc);
