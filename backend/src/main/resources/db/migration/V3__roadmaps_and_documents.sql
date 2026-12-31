CREATE TABLE imported_documents (
    id                    UUID PRIMARY KEY,
    user_id               UUID          NOT NULL,
    original_filename     VARCHAR(255)  NOT NULL,
    mime_type             VARCHAR(120)  NOT NULL,
    size_bytes            BIGINT        NOT NULL DEFAULT 0,
    sha256_hash           VARCHAR(64)   NOT NULL,
    storage_key           VARCHAR(512)  NOT NULL,
    extraction_status     VARCHAR(24)   NOT NULL DEFAULT 'PREVIEW_READY',
    extraction_method     VARCHAR(24)   NOT NULL DEFAULT 'HEURISTIC',
    preview_json          TEXT          NULL,
    warnings_json         TEXT          NULL,
    duplicate_detected    BOOLEAN       NOT NULL DEFAULT FALSE,
    committed_roadmap_id  UUID          NULL,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at            TIMESTAMP WITH TIME ZONE NULL,
    version               BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_imported_docs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_imported_docs_user_hash ON imported_documents (user_id, sha256_hash);

CREATE TABLE roadmaps (
    id                   UUID PRIMARY KEY,
    user_id              UUID         NOT NULL,
    life_area_id         UUID         NULL,
    goal_id              UUID         NULL,
    source_document_id   UUID         NULL,
    name                 VARCHAR(160) NOT NULL,
    description          TEXT         NULL,
    category             VARCHAR(80)  NULL,
    start_date           DATE         NULL,
    deadline             DATE         NULL,
    priority             VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    status               VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    estimated_minutes    INTEGER      NOT NULL DEFAULT 0,
    actual_minutes       INTEGER      NOT NULL DEFAULT 0,
    progress_percent     INTEGER      NOT NULL DEFAULT 0,
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at           TIMESTAMP WITH TIME ZONE NULL,
    version              BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_roadmaps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmaps_life_area FOREIGN KEY (life_area_id) REFERENCES life_areas (id) ON DELETE SET NULL,
    CONSTRAINT fk_roadmaps_goal FOREIGN KEY (goal_id) REFERENCES goals (id) ON DELETE SET NULL,
    CONSTRAINT fk_roadmaps_doc FOREIGN KEY (source_document_id) REFERENCES imported_documents (id) ON DELETE SET NULL
);

CREATE INDEX ix_roadmaps_user_status ON roadmaps (user_id, status);

CREATE TABLE roadmap_phases (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    roadmap_id         UUID         NOT NULL,
    name               VARCHAR(160) NOT NULL,
    description        VARCHAR(500) NULL,
    sort_order         INTEGER      NOT NULL DEFAULT 0,
    estimated_minutes  INTEGER      NOT NULL DEFAULT 0,
    deadline           DATE         NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_phases_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_phases_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE
);

CREATE INDEX ix_phases_roadmap ON roadmap_phases (roadmap_id);

CREATE TABLE subjects (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    roadmap_id         UUID         NOT NULL,
    phase_id           UUID         NOT NULL,
    name               VARCHAR(160) NOT NULL,
    description        VARCHAR(500) NULL,
    sort_order         INTEGER      NOT NULL DEFAULT 0,
    estimated_minutes  INTEGER      NOT NULL DEFAULT 0,
    deadline           DATE         NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_subjects_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_subjects_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE,
    CONSTRAINT fk_subjects_phase FOREIGN KEY (phase_id) REFERENCES roadmap_phases (id) ON DELETE CASCADE
);

CREATE INDEX ix_subjects_phase ON subjects (phase_id);

CREATE TABLE topics (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    roadmap_id         UUID         NOT NULL,
    subject_id         UUID         NOT NULL,
    name               VARCHAR(200) NOT NULL,
    description        TEXT         NULL,
    sort_order         INTEGER      NOT NULL DEFAULT 0,
    estimated_minutes  INTEGER      NOT NULL DEFAULT 60,
    actual_minutes     INTEGER      NOT NULL DEFAULT 0,
    practice_required  BOOLEAN      NOT NULL DEFAULT FALSE,
    revision_required  BOOLEAN      NOT NULL DEFAULT TRUE,
    deadline           DATE         NULL,
    status             VARCHAR(24)  NOT NULL DEFAULT 'NOT_STARTED',
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_topics_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_topics_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE,
    CONSTRAINT fk_topics_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE CASCADE
);

CREATE INDEX ix_topics_roadmap ON topics (roadmap_id);
CREATE INDEX ix_topics_subject ON topics (subject_id);

CREATE TABLE subtopics (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    roadmap_id         UUID         NOT NULL,
    topic_id           UUID         NOT NULL,
    name               VARCHAR(200) NOT NULL,
    sort_order         INTEGER      NOT NULL DEFAULT 0,
    estimated_minutes  INTEGER      NOT NULL DEFAULT 30,
    status             VARCHAR(24)  NOT NULL DEFAULT 'NOT_STARTED',
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_subtopics_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_subtopics_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);

CREATE INDEX ix_subtopics_topic ON subtopics (topic_id);

CREATE TABLE learning_tasks (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    roadmap_id         UUID         NOT NULL,
    topic_id           UUID         NOT NULL,
    subtopic_id        UUID         NULL,
    title              VARCHAR(220) NOT NULL,
    task_type          VARCHAR(24)  NOT NULL DEFAULT 'STUDY',
    estimated_minutes  INTEGER      NOT NULL DEFAULT 30,
    status             VARCHAR(24)  NOT NULL DEFAULT 'NOT_STARTED',
    sort_order         INTEGER      NOT NULL DEFAULT 0,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_learning_tasks_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_learning_tasks_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT fk_learning_tasks_subtopic FOREIGN KEY (subtopic_id) REFERENCES subtopics (id) ON DELETE SET NULL
);

CREATE INDEX ix_learning_tasks_topic ON learning_tasks (topic_id);

CREATE TABLE roadmap_dependencies (
    id               UUID PRIMARY KEY,
    user_id          UUID        NOT NULL,
    roadmap_id       UUID        NOT NULL,
    source_type      VARCHAR(24) NOT NULL,
    source_id        UUID        NOT NULL,
    depends_on_type  VARCHAR(24) NOT NULL,
    depends_on_id    UUID        NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_roadmap_deps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmap_deps_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE
);

CREATE INDEX ix_roadmap_deps_roadmap ON roadmap_dependencies (roadmap_id);

CREATE TABLE topic_progress (
    id                 UUID PRIMARY KEY,
    user_id            UUID        NOT NULL,
    topic_id           UUID        NOT NULL,
    status             VARCHAR(24) NOT NULL DEFAULT 'NOT_STARTED',
    completion_percent INTEGER     NOT NULL DEFAULT 0,
    actual_minutes     INTEGER     NOT NULL DEFAULT 0,
    notes              TEXT        NULL,
    completed_at       TIMESTAMP WITH TIME ZONE NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_topic_progress_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_topic_progress_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT uk_topic_progress_topic UNIQUE (topic_id)
);

