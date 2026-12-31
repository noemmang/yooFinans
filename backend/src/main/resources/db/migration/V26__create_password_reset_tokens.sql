-- Enlaces para restablecer la contraseña: solo se guarda el hash SHA-256 y cada uno sirve una vez
create table password_reset_tokens (
    id          bigint generated always as identity primary key,
    user_id     bigint       not null,
    -- SHA-256 del token en hexadecimal minúscula (64 caracteres)
    token_hash  varchar(64)  not null,
    expires_at  timestamptz  not null,
    created_at  timestamptz  not null,
    constraint fk_password_reset_tokens_user foreign key (user_id) references users (id) on delete cascade,
    constraint uq_password_reset_tokens_token_hash unique (token_hash),
    constraint ck_password_reset_tokens_hash_format check (token_hash ~ '^[0-9a-f]{64}$')
);

create index ix_password_reset_tokens_user_id on password_reset_tokens (user_id);
