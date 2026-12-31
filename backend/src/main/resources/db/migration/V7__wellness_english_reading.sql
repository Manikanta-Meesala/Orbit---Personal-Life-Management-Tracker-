CREATE TABLE meditation_records (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL,
    session_date     DATE         NOT NULL,
    activity_type    VARCHAR(40)  NOT NULL DEFAULT 'MEDITATION',
    duration_minutes INTEGER      NOT NULL,
    notes            VARCHAR(500) NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_meditation_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_meditation_user_date ON meditation_records (user_id, session_date);

CREATE TABLE journal_entries (
    id           UUID PRIMARY KEY,
    user_id      UUID         NOT NULL,
    entry_date   DATE         NOT NULL,
    title        VARCHAR(160) NULL,
    content      TEXT         NOT NULL,
    mood         VARCHAR(32)  NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at   TIMESTAMP WITH TIME ZONE NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_journal_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_journal_user_date ON journal_entries (user_id, entry_date);

CREATE TABLE spiritual_records (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL,
    session_date     DATE         NOT NULL,
    activity_type    VARCHAR(60)  NOT NULL DEFAULT 'REFLECTION',
    duration_minutes INTEGER      NOT NULL DEFAULT 15,
    notes            VARCHAR(500) NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_spiritual_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_spiritual_user_date ON spiritual_records (user_id, session_date);

CREATE TABLE vocabulary_entries (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL,
    word        VARCHAR(80)  NOT NULL,
    meaning     VARCHAR(400) NOT NULL,
    example     VARCHAR(400) NULL,
    mastered    BOOLEAN      NOT NULL DEFAULT FALSE,
    learned_date DATE        NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_vocab_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_vocab_user ON vocabulary_entries (user_id);

CREATE TABLE english_practice_records (
    id                UUID PRIMARY KEY,
    user_id           UUID         NOT NULL,
    practice_date     DATE         NOT NULL,
    skill_type        VARCHAR(24)  NOT NULL DEFAULT 'SPEAKING',
    duration_minutes  INTEGER      NOT NULL,
    confidence_rating INTEGER      NULL,
    notes             VARCHAR(400) NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version           BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_eng_practice_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_eng_practice_user_date ON english_practice_records (user_id, practice_date);

CREATE TABLE books (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL,
    title       VARCHAR(200) NOT NULL,
    author      VARCHAR(120) NULL,
    total_pages INTEGER      NOT NULL DEFAULT 0,
    pages_read  INTEGER      NOT NULL DEFAULT 0,
    start_date  DATE         NULL,
    end_date    DATE         NULL,
    status      VARCHAR(24)  NOT NULL DEFAULT 'READING',
    notes       TEXT         NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at  TIMESTAMP WITH TIME ZONE NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_books_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE reading_records (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL,
    book_id          UUID         NOT NULL,
    session_date     DATE         NOT NULL,
    pages_read       INTEGER      NOT NULL DEFAULT 0,
    duration_minutes INTEGER      NOT NULL DEFAULT 0,
    notes            VARCHAR(400) NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_reading_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reading_book FOREIGN KEY (book_id) REFERENCES books (id) ON DELETE CASCADE
);

