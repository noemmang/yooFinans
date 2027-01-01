-- Avisos nuevos: precio corregido por la fuente, periodos saltados de un plan y compra de un plan que falla
alter table notifications add column previous_price numeric(19,6);

alter table notifications drop constraint ck_notifications_type;
alter table notifications add constraint ck_notifications_type check (notification_type in
    ('WELCOME', 'PRICE_ABOVE', 'PRICE_BELOW', 'PLAN_EXECUTED', 'ORDER_BOUGHT', 'ORDER_SOLD', 'ORDER_REJECTED',
     'ORDER_TRANSFERRED', 'PRICE_CORRECTED', 'PLAN_SKIPPED', 'PLAN_FAILED'));

-- Cada tipo exige los datos que su texto necesita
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
        -- purchases cuenta aquí las sesiones corregidas
        when notification_type = 'PRICE_CORRECTED'
            then ticker is not null and event_date is not null and price is not null and previous_price is not null
                and purchases is not null and purchases > 0
        -- purchases cuenta aquí los periodos saltados y amount es el importe de cada uno
        when notification_type = 'PLAN_SKIPPED'
            then ticker is not null and event_date is not null and portfolio_id is not null
                and amount is not null and purchases is not null and purchases > 0
        when notification_type = 'PLAN_FAILED'
            then ticker is not null and event_date is not null and portfolio_id is not null and amount is not null
        else true
    end);
