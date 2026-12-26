-- Hora límite de órdenes de un fondo, en hora de Irlanda; los ETF no la tienen
alter table instruments add column order_cutoff time;
alter table instruments add constraint ck_instruments_order_cutoff
    check (order_cutoff is null or instrument_type = 'FUND');

-- Órdenes de fondos que esperan a que se publique su valor liquidativo
create table fund_orders (
    id               bigint generated always as identity primary key,
    portfolio_id     bigint        not null,
    instrument_id    bigint        not null,
    order_type       varchar(10)   not null,
    -- Una compra indica importe y una venta participaciones
    amount           numeric(19,2),
    shares           numeric(19,6),
    -- Comisión vigente al dar la orden
    fee_fixed        numeric(19,2) not null,
    fee_percent      numeric(9,4)  not null,
    requested_at     timestamptz   not null,
    -- Día cuyo valor liquidativo corresponde según la hora límite
    valuation_date   date          not null,
    status           varchar(10)   not null,
    rejection_reason varchar(40),
    transaction_id   bigint,
    resolved_at      timestamptz,
    constraint fk_fund_orders_portfolio foreign key (portfolio_id) references portfolios (id) on delete cascade,
    constraint fk_fund_orders_instrument foreign key (instrument_id) references instruments (id),
    constraint fk_fund_orders_transaction foreign key (transaction_id) references transactions (id) on delete cascade,
    constraint ck_fund_orders_quantity check (
        (order_type = 'BUY' and amount is not null and amount > 0 and shares is null)
        or (order_type = 'SELL' and shares is not null and shares > 0 and amount is null)),
    constraint ck_fund_orders_fees check (fee_fixed >= 0 and fee_percent >= 0),
    constraint ck_fund_orders_status check (status in ('PENDING', 'EXECUTED', 'REJECTED')),
    constraint ck_fund_orders_reason check ((status = 'REJECTED') = (rejection_reason is not null))
);

create index ix_fund_orders_portfolio on fund_orders (portfolio_id, id desc);
create index ix_fund_orders_pending on fund_orders (id) where status = 'PENDING';

-- Avisos de órdenes ejecutadas o rechazadas
alter table notifications drop constraint ck_notifications_type;
alter table notifications add constraint ck_notifications_type check (notification_type in
    ('WELCOME', 'PRICE_ABOVE', 'PRICE_BELOW', 'PLAN_EXECUTED', 'ORDER_BOUGHT', 'ORDER_SOLD', 'ORDER_REJECTED'));
alter table notifications drop constraint ck_notifications_data;
alter table notifications add constraint ck_notifications_data check (
    case
        when notification_type in ('PRICE_ABOVE', 'PRICE_BELOW')
            then ticker is not null and event_date is not null and price is not null and target_price is not null
        when notification_type = 'PLAN_EXECUTED'
            then ticker is not null and event_date is not null and portfolio_id is not null
                and amount is not null and purchases is not null and purchases > 0
        when notification_type in ('ORDER_BOUGHT', 'ORDER_SOLD')
            then ticker is not null and event_date is not null and portfolio_id is not null
                and price is not null and amount is not null
        when notification_type = 'ORDER_REJECTED'
            then ticker is not null and event_date is not null and portfolio_id is not null
        else true
    end);
