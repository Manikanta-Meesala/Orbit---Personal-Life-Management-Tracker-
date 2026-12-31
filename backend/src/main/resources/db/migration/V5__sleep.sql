CREATE TABLE sleep_records (
    id               UUID PRIMARY KEY,
    user_id          UUID             NOT NULL,
    sleep_date       DATE             NOT NULL,
    bedtime          TIMESTAMP WITH TIME ZONE NOT NULL,
    wake_time        TIMESTAMP WITH TIME ZONE NOT NULL,
    duration_minutes INTEGER          NOT NULL,
    quality_rating   INTEGER          NULL,
    notes            VARCHAR(500)     NULL,
    source           VARCHAR(24)      NOT NULL DEFAULT 'MANUAL',
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at       TIMESTAMP WITH TIME ZONE NULL,
    version          BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_sleep_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_sleep_user_date ON sleep_records (user_id, sleep_date);

