CREATE TABLE schedule_preferences (
    id                      UUID PRIMARY KEY,
    user_id                 UUID             NOT NULL,
    wake_time               TIME             NOT NULL DEFAULT '06:00:00',
    bed_time                TIME             NOT NULL DEFAULT '23:00:00',
    max_session_minutes     INTEGER          NOT NULL DEFAULT 60,
    break_minutes           INTEGER          NOT NULL DEFAULT 10,
    default_strategy        VARCHAR(24)      NOT NULL DEFAULT 'BALANCED',
    weekly_holidays         VARCHAR(64)      NOT NULL DEFAULT '',
    study_window_start      TIME             NULL,
    study_window_end        TIME             NULL,
    workout_window_start    TIME             NULL,
    workout_window_end      TIME             NULL,
    weight_priority         DOUBLE PRECISION NOT NULL DEFAULT 0.25,
    weight_deadline         DOUBLE PRECISION NOT NULL DEFAULT 0.20,
    weight_missed           DOUBLE PRECISION NOT NULL DEFAULT 0.15,
    weight_revision         DOUBLE PRECISION NOT NULL DEFAULT 0.15,
    weight_balance          DOUBLE PRECISION NOT NULL DEFAULT 0.25,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version                 BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_sched_prefs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_sched_prefs_user UNIQUE (user_id)
);

CREATE TABLE fixed_commitments (
    id           UUID PRIMARY KEY,
    user_id      UUID        NOT NULL,
    life_area_id UUID        NULL,
    title        VARCHAR(160) NOT NULL,
    category     VARCHAR(40)  NOT NULL DEFAULT 'FIXED',
    days_of_week VARCHAR(64)  NOT NULL DEFAULT 'MON,TUE,WED,THU,FRI,SAT,SUN',
    start_time   TIME         NOT NULL,
    end_time     TIME         NOT NULL,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_fixed_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_fixed_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL
);

CREATE INDEX ix_fixed_commitments_user ON fixed_commitments (user_id);

CREATE TABLE daily_schedules (
    id            UUID PRIMARY KEY,
    user_id       UUID        NOT NULL,
    schedule_date DATE        NOT NULL,
    strategy      VARCHAR(24) NOT NULL DEFAULT 'BALANCED',
    notes         TEXT        NULL,
    generated_at  TIMESTAMP WITH TIME ZONE NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version       BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_daily_sched_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_daily_sched_user_date UNIQUE (user_id, schedule_date)
);

CREATE INDEX ix_daily_schedules_user_date ON daily_schedules (user_id, schedule_date);

CREATE TABLE schedule_items (
    id                UUID PRIMARY KEY,
    user_id           UUID         NOT NULL,
    daily_schedule_id UUID         NOT NULL,
    activity_id       UUID         NULL,
    topic_id          UUID         NULL,
    life_area_id      UUID         NULL,
    title             VARCHAR(200) NOT NULL,
    category          VARCHAR(40)  NOT NULL DEFAULT 'TASK',
    start_time        TIME         NOT NULL,
    end_time          TIME         NOT NULL,
    planned_minutes   INTEGER      NOT NULL DEFAULT 30,
    actual_minutes    INTEGER      NOT NULL DEFAULT 0,
    priority          VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    status            VARCHAR(24)  NOT NULL DEFAULT 'PLANNED',
    source_type       VARCHAR(24)  NOT NULL DEFAULT 'MANUAL',
    generated_by      VARCHAR(16)  NOT NULL DEFAULT 'USER',
    is_locked         BOOLEAN      NOT NULL DEFAULT FALSE,
    reason            VARCHAR(320) NULL,
    notes             TEXT         NULL,
    sort_order        INTEGER      NOT NULL DEFAULT 0,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at        TIMESTAMP WITH TIME ZONE NULL,
    version           BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_sched_items_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_sched_items_schedule FOREIGN KEY (daily_schedule_id) REFERENCES daily_schedules (id) ON DELETE CASCADE,
    CONSTRAINT fk_sched_items_activity FOREIGN KEY (activity_id) REFERENCES activities (id) ON DELETE SET NULL,
    CONSTRAINT fk_sched_items_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE SET NULL,
    CONSTRAINT fk_sched_items_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL
);

CREATE INDEX ix_schedule_items_sched_time ON schedule_items (daily_schedule_id, start_time, end_time);
CREATE INDEX ix_schedule_items_user ON schedule_items (user_id);

CREATE TABLE activity_sessions (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    activity_id        UUID         NULL,
    schedule_item_id   UUID         NULL,
    topic_id           UUID         NULL,
    title              VARCHAR(200) NOT NULL,
    status             VARCHAR(16)  NOT NULL DEFAULT 'RUNNING',
    started_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    ended_at           TIMESTAMP WITH TIME ZONE NULL,
    planned_minutes    INTEGER      NOT NULL DEFAULT 0,
    active_seconds     BIGINT       NOT NULL DEFAULT 0,
    paused_seconds     BIGINT       NOT NULL DEFAULT 0,
    interruption_count INTEGER      NOT NULL DEFAULT 0,
    manual_entry       BOOLEAN      NOT NULL DEFAULT FALSE,
    notes              TEXT         NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at         TIMESTAMP WITH TIME ZONE NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_activity FOREIGN KEY (activity_id) REFERENCES activities (id) ON DELETE SET NULL,
    CONSTRAINT fk_sessions_sched_item FOREIGN KEY (schedule_item_id) REFERENCES schedule_items (id) ON DELETE SET NULL,
    CONSTRAINT fk_sessions_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE SET NULL
);

CREATE INDEX ix_activity_sessions_user_status ON activity_sessions (user_id, status);
CREATE INDEX ix_activity_sessions_user_started ON activity_sessions (user_id, started_at);

CREATE TABLE session_events (
    id          UUID PRIMARY KEY,
    user_id     UUID        NOT NULL,
    session_id  UUID        NOT NULL,
    event_type  VARCHAR(16) NOT NULL,
    event_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    notes       VARCHAR(300) NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_session_events_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_session_events_session FOREIGN KEY (session_id) REFERENCES activity_sessions (id) ON DELETE CASCADE
);

CREATE INDEX ix_session_events_session ON session_events (session_id, event_at);

