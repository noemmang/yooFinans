-- Idioma de los avisos por correo; null = el usuario no quiere recibirlos
alter table users add column notification_language varchar(2);
alter table users add constraint ck_users_notification_language check (notification_language in ('es', 'en'));
