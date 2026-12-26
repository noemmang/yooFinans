-- Traspasos entre fondos: dos operaciones enlazadas, salida del origen y entrada en el destino
alter table transactions alter column transaction_type type varchar(20);
alter table transactions add column source_transaction_id bigint;
alter table transactions drop constraint ck_transactions_type;
alter table transactions add constraint ck_transactions_type
    check (transaction_type in ('BUY', 'SELL', 'TRANSFER_OUT', 'TRANSFER_IN'));
-- Solo la entrada apunta a su salida, y cada salida tiene una sola entrada
alter table transactions add constraint ck_transactions_source
    check ((transaction_type = 'TRANSFER_IN') = (source_transaction_id is not null));
alter table transactions add constraint uq_transactions_source unique (source_transaction_id);
alter table transactions add constraint fk_transactions_source
    foreign key (source_transaction_id) references transactions (id) on delete cascade;
alter table transactions add constraint ck_transactions_transfer_fee
    check (transaction_type in ('BUY', 'SELL') or fee = 0);

-- Órdenes de traspaso: participaciones del origen y fondo de destino
alter table fund_orders alter column order_type type varchar(20);
alter table fund_orders add column target_instrument_id bigint;
alter table fund_orders add constraint fk_fund_orders_target
    foreign key (target_instrument_id) references instruments (id);
alter table fund_orders drop constraint ck_fund_orders_quantity;
alter table fund_orders add constraint ck_fund_orders_quantity check (
    (order_type = 'BUY' and amount is not null and amount > 0 and shares is null and target_instrument_id is null)
    or (order_type = 'SELL' and shares is not null and shares > 0 and amount is null and target_instrument_id is null)
    or (order_type = 'TRANSFER_OUT' and shares is not null and shares > 0 and amount is null
        and target_instrument_id is not null and target_instrument_id <> instrument_id));

-- Aviso de traspaso ejecutado
alter table notifications drop constraint ck_notifications_type;
alter table notifications add constraint ck_notifications_type check (notification_type in
    ('WELCOME', 'PRICE_ABOVE', 'PRICE_BELOW', 'PLAN_EXECUTED', 'ORDER_BOUGHT', 'ORDER_SOLD', 'ORDER_REJECTED',
     'ORDER_TRANSFERRED'));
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
        when notification_type = 'ORDER_TRANSFERRED'
            then ticker is not null and event_date is not null and portfolio_id is not null and amount is not null
        else true
    end);
