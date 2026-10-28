-- =============================================================================
-- Schéma PostgreSQL de WebBase (idempotent : peut être rejoué sans risque).
-- Appliqué par scripts/install.sh.
-- =============================================================================

-- Comptes utilisateurs. Le mot de passe n'est JAMAIS stocké en clair :
-- password_hash contient "pbkdf2_sha256$itérations$sel$empreinte".
CREATE TABLE IF NOT EXISTS app_user (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Les identifiants sont toujours stockés en minuscules
    CONSTRAINT app_user_username_lower CHECK (username = lower(username))
);

-- Notes personnelles : chaque note appartient à un seul utilisateur.
CREATE TABLE IF NOT EXISTS note (
    id         BIGSERIAL     PRIMARY KEY,
    owner_id   BIGINT        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    title      VARCHAR(100)  NOT NULL,
    content    VARCHAR(2000) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_note_owner ON note(owner_id);
