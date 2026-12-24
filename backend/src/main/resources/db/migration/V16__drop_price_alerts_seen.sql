-- Lo leído o no leído pasa a controlarlo la tabla notifications
alter table price_alerts drop column seen;
