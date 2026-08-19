-- =====================================================================
-- NCJIS - V007 : cross-cutting concerns (notifications, audit trail)
-- =====================================================================

CREATE TABLE notifications (
    id          UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID              NOT NULL,
    type        notification_type NOT NULL DEFAULT 'INFO',
    entity_type VARCHAR(60),
    entity_id   UUID,
    message     VARCHAR(500)      NOT NULL,
    is_read     BOOLEAN           NOT NULL DEFAULT FALSE,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

COMMENT ON COLUMN notifications.is_read IS 'Named is_read because READ is a reserved word in several SQL dialects; exposed as "read" in the API payload.';

-- The inbox query is always "unread first, newest first, for one user".
CREATE INDEX idx_notifications_user_unread ON notifications (user_id, is_read, created_at DESC);

CREATE TABLE audit_logs (
    -- Append-only log: a monotonic bigint is a better fit than a random UUID.
    id          BIGSERIAL    PRIMARY KEY,
    user_id     UUID,
    action      VARCHAR(60)  NOT NULL,
    entity_type VARCHAR(60)  NOT NULL,
    entity_id   UUID,
    description VARCHAR(500),
    old_value   TEXT,
    new_value   TEXT,
    ip_address  VARCHAR(60),
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    -- The audit trail outlives the account it refers to: never cascade a delete
    -- into it, just detach the actor.
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_logs_user     ON audit_logs (user_id);
CREATE INDEX idx_audit_logs_entity   ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_occurred ON audit_logs (occurred_at DESC);
CREATE INDEX idx_audit_logs_action   ON audit_logs (action);
