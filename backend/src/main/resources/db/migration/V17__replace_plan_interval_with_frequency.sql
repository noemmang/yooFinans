-- Los planes pasan de "cada N semanas o meses" a una frecuencia: diaria, semanal, mensual, trimestral o anual
alter table investment_plans drop constraint ck_investment_plans_frequency;

-- Los intervalos sin equivalente (por ejemplo cada 2 semanas) se eliminan; sus compras se conservan
delete from investment_plans
where not ((frequency = 'WEEKS' and every_count = 1) or (frequency = 'MONTHS' and every_count in (1, 3, 12)));

update investment_plans set frequency = case
    when frequency = 'WEEKS' then 'WEEKLY'
    when every_count = 1 then 'MONTHLY'
    when every_count = 3 then 'QUARTERLY'
    else 'ANNUAL'
end;

-- Al borrar la columna se borra también su restricción
alter table investment_plans drop column every_count;

alter table investment_plans add constraint ck_investment_plans_frequency
    check (frequency in ('DAILY', 'WEEKLY', 'MONTHLY', 'QUARTERLY', 'ANNUAL'));
