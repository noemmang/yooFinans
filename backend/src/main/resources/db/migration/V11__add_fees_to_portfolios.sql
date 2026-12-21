-- Comisiones de cada cartera: un importe fijo y un porcentaje (de 0 a 10) por compra y por venta; todas a 0 al abrirla
alter table portfolios
    add column buy_fee_fixed    numeric(19,2) not null default 0,
    add column buy_fee_percent  numeric(7,4)  not null default 0,
    add column sell_fee_fixed   numeric(19,2) not null default 0,
    add column sell_fee_percent numeric(7,4)  not null default 0,
    add constraint ck_portfolios_buy_fee_fixed_range check (buy_fee_fixed >= 0 and buy_fee_fixed <= 1000),
    add constraint ck_portfolios_buy_fee_percent_range check (buy_fee_percent >= 0 and buy_fee_percent <= 10),
    add constraint ck_portfolios_sell_fee_fixed_range check (sell_fee_fixed >= 0 and sell_fee_fixed <= 1000),
    add constraint ck_portfolios_sell_fee_percent_range check (sell_fee_percent >= 0 and sell_fee_percent <= 10);
