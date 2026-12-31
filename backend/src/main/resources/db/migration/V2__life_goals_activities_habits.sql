CREATE TABLE life_areas (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    name            VARCHAR(80)  NOT NULL,
    description     VARCHAR(400) NULL,
    icon            VARCHAR(40)  NOT NULL DEFAULT 'circle',
    color           VARCHAR(24)  NOT NULL DEFAULT '#4F46E5',
    priority        INTEGER      NOT NULL DEFAULT 3,
    sort_order      INTEGER      NOT NULL DEFAULT 0,
    is_default      BOOLEAN      NOT NULL DEFAULT FALSE,
    archived        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at      TIMESTAMP WITH TIME ZONE NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_life_areas_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_life_areas_user_id ON life_areas (user_id);

CREATE TABLE goals (
    id               UUID PRIMARY KEY,
    user_id          UUID          NOT NULL,
    life_area_id     UUID          NULL,
    title            VARCHAR(160)  NOT NULL,
    description      TEXT          NULL,
    horizon          VARCHAR(24)   NOT NULL DEFAULT 'MONTHLY',
    priority         VARCHAR(16)   NOT NULL DEFAULT 'MEDIUM',
    status           VARCHAR(24)   NOT NULL DEFAULT 'ACTIVE',
    start_date       DATE          NULL,
    target_date      DATE          NULL,
    target_value     DOUBLE PRECISION NULL,
    current_value    DOUBLE PRECISION NOT NULL DEFAULT 0,
    target_unit      VARCHAR(40)   NULL,
    progress_percent INTEGER       NOT NULL DEFAULT 0,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at       TIMESTAMP WITH TIME ZONE NULL,
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_goals_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_goals_life_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL
);

CREATE INDEX ix_goals_user_status ON goals (user_id, status);
CREATE INDEX ix_goals_user_target_date ON goals (user_id, target_date);

CREATE TABLE goal_milestones (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL,
    goal_id      UUID         NOT NULL,
    title        VARCHAR(160) NOT NULL,
    description  VARCHAR(400) NULL,
    due_date     DATE         NULL,
    completed    BOOLEAN      NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMP WITH TIME ZONE NULL,
    sort_order   INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_milestones_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_milestones_goal FOREIGN KEY (goal_id) REFERENCES goals (id) ON DELETE CASCADE
);

CREATE INDEX ix_goal_milestones_goal ON goal_milestones (goal_id);

CREATE TABLE activity_categories (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL,
    name       VARCHAR(80) NOT NULL,
    color      VARCHAR(24) NOT NULL DEFAULT '#64748B',
    icon       VARCHAR(40) NOT NULL DEFAULT 'tag',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version    BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_activity_categories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_activity_categories_user ON activity_categories (user_id);

CREATE TABLE recurring_rules (
    id             UUID PRIMARY KEY,
    user_id        UUID        NOT NULL,
    frequency      VARCHAR(16) NOT NULL,
    interval_value INTEGER     NOT NULL DEFAULT 1,
    days_of_week   VARCHAR(64) NULL,
    start_date     DATE        NOT NULL,
    end_date       DATE        NULL,
    active         BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version        BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_recurring_rules_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_recurring_rules_user ON recurring_rules (user_id);

CREATE TABLE activities (
    id                 UUID PRIMARY KEY,
    user_id            UUID             NOT NULL,
    life_area_id       UUID             NULL,
    category_id        UUID             NULL,
    goal_id            UUID             NULL,
    recurring_rule_id  UUID             NULL,
    name               VARCHAR(160)     NOT NULL,
    description        TEXT             NULL,
    scheduled_date     DATE             NULL,
    start_time         TIME             NULL,
    end_time           TIME             NULL,
    estimated_minutes  INTEGER          NOT NULL DEFAULT 30,
    actual_minutes     INTEGER          NOT NULL DEFAULT 0,
    priority           VARCHAR(16)      NOT NULL DEFAULT 'MEDIUM',
    tracking_type      VARCHAR(24)      NOT NULL DEFAULT 'SIMPLE',
    target_value       DOUBLE PRECISION NULL,
    achieved_value     DOUBLE PRECISION NULL,
    target_unit        VARCHAR(40)      NULL,
    custom_config_json TEXT             NULL,
    status             VARCHAR(24)      NOT NULL DEFAULT 'PENDING',
    completed_at       TIMESTAMP WITH TIME ZONE NULL,
    notes              TEXT             NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at         TIMESTAMP WITH TIME ZONE NULL,
    version            BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_activities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_activities_life_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_category FOREIGN KEY (category_id) REFERENCES activity_categories (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_goal FOREIGN KEY (goal_id) REFERENCES goals (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_recurring FOREIGN KEY (recurring_rule_id) REFERENCES recurring_rules (id) ON DELETE SET NULL
);

CREATE INDEX ix_activities_user_date ON activities (user_id, scheduled_date);
CREATE INDEX ix_activities_user_status ON activities (user_id, status);
CREATE INDEX ix_activities_life_area ON activities (life_area_id);
CREATE INDEX ix_activities_goal ON activities (goal_id);

CREATE TABLE habits (
    id             UUID PRIMARY KEY,
    user_id        UUID             NOT NULL,
    life_area_id   UUID             NULL,
    name           VARCHAR(120)     NOT NULL,
    description    VARCHAR(400)     NULL,
    habit_type     VARCHAR(24)      NOT NULL DEFAULT 'YES_NO',
    frequency      VARCHAR(16)      NOT NULL DEFAULT 'DAILY',
    target_value   DOUBLE PRECISION NOT NULL DEFAULT 1,
    target_unit    VARCHAR(32)      NULL,
    weekly_target  INTEGER          NOT NULL DEFAULT 7,
    scheduled_days VARCHAR(64)      NULL,
    rest_days      VARCHAR(64)      NULL,
    reminder_time  TIME             NULL,
    start_date     DATE             NOT NULL,
    archived       BOOLEAN          NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at     TIMESTAMP WITH TIME ZONE NULL,
    version        BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_habits_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_habits_life_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL
);

CREATE INDEX ix_habits_user_id ON habits (user_id);

CREATE TABLE habit_logs (
    id          UUID PRIMARY KEY,
    user_id     UUID             NOT NULL,
    habit_id    UUID             NOT NULL,
    log_date    DATE             NOT NULL,
    status      VARCHAR(16)      NOT NULL DEFAULT 'COMPLETED',
    logged_value DOUBLE PRECISION NOT NULL DEFAULT 0,
    notes       VARCHAR(400)     NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version     BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_habit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_habit_logs_habit FOREIGN KEY (habit_id) REFERENCES habits (id) ON DELETE CASCADE,
    CONSTRAINT uk_habit_logs_habit_date UNIQUE (habit_id, log_date)
);

CREATE INDEX ix_habit_logs_user_date ON habit_logs (user_id, log_date);
