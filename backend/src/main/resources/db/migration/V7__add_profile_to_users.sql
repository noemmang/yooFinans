-- Perfil del usuario: nombre opcional (único sin distinguir mayúsculas) y foto como JPEG pequeño en data URL (base64)
alter table users
    add column username varchar(30),
    add column avatar   varchar(30000),
    add constraint ck_users_username_format check (username ~ '^[A-Za-z0-9_.-]{3,30}$'),
    add constraint ck_users_avatar_format check (avatar ~ '^data:image/jpeg;base64,[A-Za-z0-9+/]+={0,2}$');

create unique index uq_users_username on users (lower(username));
