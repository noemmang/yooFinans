-- Refresh tokens: solo se guarda el hash SHA-256 (nunca el token) para poder revocarlos y detectar reutilizaciones
create table refresh_tokens (
    id          bigint generated always as identity primary key,
    user_id     bigint       not null,
    -- SHA-256 del token en hexadecimal minúscula (64 caracteres)
    token_hash  varchar(64)  not null,
    expires_at  timestamptz  not null,
    -- Se rellena al usar el token (rotación), al cerrar sesión o al detectar reutilización
    revoked_at  timestamptz,
    created_at  timestamptz  not null default now(),
    constraint fk_refresh_tokens_user foreign key (user_id) references users (id) on delete cascade,
    constraint uq_refresh_tokens_token_hash unique (token_hash),
    constraint ck_refresh_tokens_hash_format check (token_hash ~ '^[0-9a-f]{64}$')
);

create index ix_refresh_tokens_user_id on refresh_tokens (user_id);