-- Las carteras dejan de tener saldo: el dinero es ilimitado y cada compra cuenta como dinero aportado
-- Al borrar la columna se borra también su restricción ck_portfolios_cash_balance_not_negative
alter table portfolios drop column cash_balance;
