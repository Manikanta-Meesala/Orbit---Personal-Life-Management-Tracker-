CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(320) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    role            VARCHAR(32)  NOT NULL DEFAULT 'USER',
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at      TIMESTAMP WITH TIME ZONE NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE INDEX ix_users_active ON users (active) WHERE deleted_at IS NULL;

CREATE TABLE refresh_tokens (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    token_hash      VARCHAR(128) NOT NULL,
    expires_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at      TIMESTAMP WITH TIME ZONE NULL,
    replaced_by     UUID         NULL,
    user_agent      VARCHAR(255) NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX ix_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX ix_refresh_tokens_expires ON refresh_tokens (expires_at);

CREATE TABLE user_preferences (
    id                        UUID PRIMARY KEY,
    user_id                   UUID         NOT NULL,
    timezone                  VARCHAR(64)  NOT NULL DEFAULT 'Asia/Kolkata',
    date_format               VARCHAR(32)  NOT NULL DEFAULT 'DD MMM YYYY',
    clock_format              VARCHAR(8)   NOT NULL DEFAULT '12H',
    theme_mode                VARCHAR(16)  NOT NULL DEFAULT 'SYSTEM',
    accent_color              VARCHAR(32)  NOT NULL DEFAULT 'indigo',
    default_study_minutes     INTEGER      NOT NULL DEFAULT 50,
    default_break_minutes     INTEGER      NOT NULL DEFAULT 10,
    daily_start_time          TIME         NOT NULL DEFAULT '06:00:00',
    daily_end_time            TIME         NOT NULL DEFAULT '23:00:00',
    weekly_rest_days          VARCHAR(64)  NOT NULL DEFAULT 'SUNDAY',
    notifications_enabled     BOOLEAN      NOT NULL DEFAULT FALSE,
    ai_processing_consent     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version                   BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_user_preferences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_user_preferences_user UNIQUE (user_id)
);

CREATE TABLE user_modules (
    id          UUID PRIMARY KEY,
    user_id     UUID        NOT NULL,
    module_key  VARCHAR(64) NOT NULL,
    enabled     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_user_modules_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_user_modules_user_key UNIQUE (user_id, module_key)
);

CREATE INDEX ix_user_modules_user_id ON user_modules (user_id);

CREATE TABLE dashboard_layouts (
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL,
    layout_json  TEXT NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version      BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_dashboard_layouts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_dashboard_layouts_user UNIQUE (user_id)
);

