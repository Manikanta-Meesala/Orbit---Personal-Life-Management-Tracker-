CREATE TABLE workout_plans (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL,
    name        VARCHAR(120) NOT NULL,
    split_type  VARCHAR(24)  NOT NULL DEFAULT 'PPL',
    description VARCHAR(400) NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at  TIMESTAMP WITH TIME ZONE NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_workout_plans_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE workout_plan_days (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL,
    plan_id      UUID         NOT NULL,
    name         VARCHAR(100) NOT NULL,
    muscle_group VARCHAR(60)  NULL,
    day_order    INTEGER      NOT NULL DEFAULT 0,
    rest_day     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_plan_days_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_plan_days_plan FOREIGN KEY (plan_id) REFERENCES workout_plans (id) ON DELETE CASCADE
);

CREATE TABLE exercises (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL,
    name         VARCHAR(120) NOT NULL,
    muscle_group VARCHAR(60)  NOT NULL,
    description  VARCHAR(400) NULL,
    is_custom    BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at   TIMESTAMP WITH TIME ZONE NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_exercises_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_exercises_user ON exercises (user_id);

CREATE TABLE workout_plan_exercises (
    id              UUID PRIMARY KEY,
    user_id         UUID    NOT NULL,
    plan_day_id     UUID    NOT NULL,
    exercise_id     UUID    NOT NULL,
    target_sets     INTEGER NOT NULL DEFAULT 3,
    target_reps     INTEGER NOT NULL DEFAULT 10,
    rest_seconds    INTEGER NOT NULL DEFAULT 90,
    sort_order      INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version         BIGINT  NOT NULL DEFAULT 0,
    CONSTRAINT fk_wpe_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_wpe_day FOREIGN KEY (plan_day_id) REFERENCES workout_plan_days (id) ON DELETE CASCADE,
    CONSTRAINT fk_wpe_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);

CREATE TABLE workout_sessions (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL,
    plan_id          UUID         NULL,
    workout_date     DATE         NOT NULL,
    title            VARCHAR(120) NOT NULL,
    muscle_group     VARCHAR(60)  NULL,
    duration_minutes INTEGER      NOT NULL DEFAULT 60,
    notes            TEXT         NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at       TIMESTAMP WITH TIME ZONE NULL,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_ws_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ws_plan FOREIGN KEY (plan_id) REFERENCES workout_plans (id) ON DELETE SET NULL
);

CREATE INDEX ix_workout_sessions_user_date ON workout_sessions (user_id, workout_date);

CREATE TABLE workout_sets (
    id               UUID PRIMARY KEY,
    user_id          UUID             NOT NULL,
    session_id       UUID             NOT NULL,
    exercise_id      UUID             NOT NULL,
    set_number       INTEGER          NOT NULL DEFAULT 1,
    reps             INTEGER          NOT NULL DEFAULT 0,
    weight_kg        DOUBLE PRECISION NOT NULL DEFAULT 0,
    duration_seconds INTEGER          NULL,
    rest_seconds     INTEGER          NULL,
    is_pr            BOOLEAN          NOT NULL DEFAULT FALSE,
    notes            VARCHAR(300)     NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_wsets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_wsets_session FOREIGN KEY (session_id) REFERENCES workout_sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_wsets_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);

CREATE INDEX ix_workout_sets_exercise ON workout_sets (user_id, exercise_id);

CREATE TABLE body_measurements (
    id            UUID PRIMARY KEY,
    user_id       UUID             NOT NULL,
    measured_date DATE             NOT NULL,
    weight_kg     DOUBLE PRECISION NULL,
    height_cm     DOUBLE PRECISION NULL,
    chest_cm      DOUBLE PRECISION NULL,
    waist_cm      DOUBLE PRECISION NULL,
    shoulders_cm  DOUBLE PRECISION NULL,
    arms_cm       DOUBLE PRECISION NULL,
    notes         VARCHAR(400)     NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version       BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_bm_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_body_measurements_user_date ON body_measurements (user_id, measured_date);

