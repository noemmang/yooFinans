-- Usuarios de la aplicación; el correo se guarda siempre normalizado (minúsculas, sin espacios)
create table users (
    id            bigint generated always as identity primary key,
    email         varchar(254) not null,
    password_hash varchar(255) not null,
    created_at    timestamptz  not null default now(),
    constraint uq_users_email unique (email),
    constraint ck_users_email_lowercase check (email = lower(email)),
    constraint ck_users_email_format check (email ~ '^[^@[:space:]]+@[^@[:space:]]+$')
);