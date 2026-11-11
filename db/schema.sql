-- =============================================================================
-- Schéma PostgreSQL de todoPlan (idempotent : peut être rejoué sans risque).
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

-- Projets : regroupent des tâches. Supprimer un projet NE supprime PAS ses tâches
-- (elles deviennent « sans projet »).
CREATE TABLE IF NOT EXISTS project (
    id          BIGSERIAL     PRIMARY KEY,
    owner_id    BIGINT        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    name        VARCHAR(100)  NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    status      VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE'
                CHECK (status IN ('ACTIVE', 'ON_HOLD', 'DONE', 'ARCHIVED')),
    -- Couleur d'affichage (liste fermée : le CSS interdit les styles « inline »)
    color       VARCHAR(10)   NOT NULL DEFAULT 'CYAN'
                CHECK (color IN ('CYAN', 'BLUE', 'VIOLET', 'PINK', 'GREEN', 'ORANGE')),
    start_date  DATE,
    due_date    DATE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT project_dates_ok CHECK (start_date IS NULL OR due_date IS NULL OR due_date >= start_date)
);
CREATE INDEX IF NOT EXISTS idx_project_owner ON project(owner_id);

-- Tâches (anciennes « notes ») : dates de début et de fin prévue, statut, priorité, estimation.
CREATE TABLE IF NOT EXISTS task (
    id              BIGSERIAL     PRIMARY KEY,
    owner_id        BIGINT        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    project_id      BIGINT        REFERENCES project(id) ON DELETE SET NULL,
    title           VARCHAR(100)  NOT NULL,
    description     VARCHAR(2000) NOT NULL DEFAULT '',
    status          VARCHAR(12)   NOT NULL DEFAULT 'TODO'
                    CHECK (status IN ('TODO', 'IN_PROGRESS', 'BLOCKED', 'DONE')),
    priority        VARCHAR(10)   NOT NULL DEFAULT 'NORMAL'
                    CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    start_date      DATE,                      -- date de commencement
    due_date        DATE,                      -- date de fin prévue
    completed_date  DATE,                      -- date de fin réelle (renseignée au passage à « Terminée »)
    estimated_hours INTEGER       CHECK (estimated_hours IS NULL OR estimated_hours BETWEEN 0 AND 10000),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT task_dates_ok CHECK (start_date IS NULL OR due_date IS NULL OR due_date >= start_date)
);
CREATE INDEX IF NOT EXISTS idx_task_owner_due ON task(owner_id, due_date);
CREATE INDEX IF NOT EXISTS idx_task_project   ON task(project_id);

-- Étapes d'une tâche, avec leur propre échéance prévue.
CREATE TABLE IF NOT EXISTS task_step (
    id         BIGSERIAL    PRIMARY KEY,
    task_id    BIGINT       NOT NULL REFERENCES task(id) ON DELETE CASCADE,
    title      VARCHAR(100) NOT NULL,
    due_date   DATE,
    done       BOOLEAN      NOT NULL DEFAULT FALSE,
    position   INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_step_task ON task_step(task_id);

-- Réglages de l'application (nom, couleurs, limites...), modifiables depuis /admin/settings.
-- Une ligne par réglage modifié ; un réglage absent prend sa valeur par défaut.
CREATE TABLE IF NOT EXISTS app_setting (
    setting_key   VARCHAR(50)  PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Images de personnalisation : logo et icône du site (favicon). Contenu vérifié avant stockage.
CREATE TABLE IF NOT EXISTS app_asset (
    name         VARCHAR(20) PRIMARY KEY CHECK (name IN ('logo', 'favicon')),
    content_type VARCHAR(50) NOT NULL,
    data         BYTEA       NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
