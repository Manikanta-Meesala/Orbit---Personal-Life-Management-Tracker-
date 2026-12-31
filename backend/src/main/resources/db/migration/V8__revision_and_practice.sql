CREATE TABLE revision_records (
    id                UUID PRIMARY KEY,
    user_id           UUID         NOT NULL,
    topic_id          UUID         NOT NULL,
    revision_number   INTEGER      NOT NULL DEFAULT 1,
    revised_date      DATE         NOT NULL,
    confidence_rating INTEGER      NOT NULL DEFAULT 3,
    interval_days     INTEGER      NOT NULL DEFAULT 1,
    next_review_date  DATE         NOT NULL,
    duration_minutes  INTEGER      NOT NULL DEFAULT 0,
    notes             VARCHAR(500) NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version           BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_revision_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_revision_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);

CREATE INDEX ix_revision_user_next ON revision_records (user_id, next_review_date);
CREATE INDEX ix_revision_topic ON revision_records (topic_id);

CREATE TABLE practice_records (
    id                UUID PRIMARY KEY,
    user_id           UUID             NOT NULL,
    topic_id          UUID             NULL,
    roadmap_id        UUID             NULL,
    practice_type     VARCHAR(24)      NOT NULL DEFAULT 'PYQ',
    practice_date     DATE             NOT NULL,
    total_questions   INTEGER          NOT NULL DEFAULT 0,
    correct_answers   INTEGER          NOT NULL DEFAULT 0,
    incorrect_answers INTEGER          NOT NULL DEFAULT 0,
    accuracy_percent  DOUBLE PRECISION NOT NULL DEFAULT 0,
    duration_minutes  INTEGER          NOT NULL DEFAULT 0,
    notes             VARCHAR(500)     NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version           BIGINT           NOT NULL DEFAULT 0,
    CONSTRAINT fk_practice_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_practice_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE SET NULL,
    CONSTRAINT fk_practice_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE SET NULL
);

CREATE INDEX ix_practice_user_date ON practice_records (user_id, practice_date);

