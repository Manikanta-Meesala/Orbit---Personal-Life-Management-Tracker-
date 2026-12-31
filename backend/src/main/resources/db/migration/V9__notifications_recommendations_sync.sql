CREATE TABLE notifications (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL,
    type          VARCHAR(40)  NOT NULL,
    title         VARCHAR(160) NOT NULL,
    message       VARCHAR(500) NOT NULL,
    is_read       BOOLEAN      NOT NULL DEFAULT FALSE,
    scheduled_for TIMESTAMP WITH TIME ZONE NULL,
    read_at       TIMESTAMP WITH TIME ZONE NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_notifications_user_read ON notifications (user_id, is_read);

CREATE TABLE push_subscriptions (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL,
    endpoint    VARCHAR(512) NOT NULL,
    p256dh_key  VARCHAR(255) NOT NULL,
    auth_key    VARCHAR(255) NOT NULL,
    user_agent  VARCHAR(255) NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_push_sub_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_push_sub_endpoint UNIQUE (endpoint)
);

CREATE TABLE recommendations (
    id                 UUID PRIMARY KEY,
    user_id            UUID         NOT NULL,
    category           VARCHAR(40)  NOT NULL,
    suggested_action   VARCHAR(220) NOT NULL,
    reason             VARCHAR(500) NOT NULL,
    priority           VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    suggested_time     VARCHAR(40)  NULL,
    estimated_minutes  INTEGER      NOT NULL DEFAULT 30,
    status             VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    source_entity_type VARCHAR(32)  NULL,
    source_entity_id   UUID         NULL,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_recs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_recommendations_user_status ON recommendations (user_id, status);

CREATE TABLE sync_operations (
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL,
    client_op_id  UUID         NOT NULL,
    entity_type   VARCHAR(40)  NOT NULL,
    entity_id     UUID         NULL,
    operation     VARCHAR(24)  NOT NULL,
    status        VARCHAR(24)  NOT NULL,
    payload_json  TEXT         NULL,
    message       VARCHAR(400) NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_sync_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_sync_client_op UNIQUE (user_id, client_op_id)
);

CREATE INDEX ix_sync_user ON sync_operations (user_id);

