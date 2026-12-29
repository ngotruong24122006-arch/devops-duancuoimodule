CREATE TABLE notifications (
    id             BIGSERIAL PRIMARY KEY,
    event_id       VARCHAR(36)   NOT NULL,
    user_id        BIGINT        NOT NULL,
    type           VARCHAR(30)   NOT NULL,
    title          VARCHAR(200)  NOT NULL,
    message        VARCHAR(1000) NOT NULL,
    course_id      BIGINT,
    read_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ   NOT NULL,
    email_status   VARCHAR(20)   NOT NULL DEFAULT 'NOT_REQUIRED',
    email_attempts INTEGER       NOT NULL DEFAULT 0,
    next_retry_at  TIMESTAMPTZ,
    email_sent_at  TIMESTAMPTZ,
    last_error     VARCHAR(300),
    CONSTRAINT uk_notifications_event_user UNIQUE (event_id, user_id),
    CONSTRAINT ck_notifications_email_status CHECK (email_status IN ('NOT_REQUIRED', 'PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX idx_notifications_user ON notifications (user_id, id DESC);
CREATE INDEX idx_notifications_unread ON notifications (user_id) WHERE read_at IS NULL;
CREATE INDEX idx_notifications_email_due ON notifications (next_retry_at) WHERE email_status = 'PENDING';
