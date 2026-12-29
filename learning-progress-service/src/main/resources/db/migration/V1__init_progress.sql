CREATE TABLE lesson_progress (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT      NOT NULL,
    course_id       BIGINT      NOT NULL,
    lesson_id       BIGINT      NOT NULL,
    view_count      INTEGER     NOT NULL DEFAULT 0,
    first_viewed_at TIMESTAMPTZ,
    last_viewed_at  TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    CONSTRAINT uk_lesson_progress UNIQUE (student_id, lesson_id)
);

CREATE INDEX idx_lesson_progress_course ON lesson_progress (student_id, course_id);

CREATE TABLE course_progress (
    id                BIGSERIAL PRIMARY KEY,
    student_id        BIGINT      NOT NULL,
    course_id         BIGINT      NOT NULL,
    total_lessons     INTEGER     NOT NULL DEFAULT 0,
    completed_lessons INTEGER     NOT NULL DEFAULT 0,
    percent_complete  INTEGER     NOT NULL DEFAULT 0,
    started_at        TIMESTAMPTZ NOT NULL,
    last_activity_at  TIMESTAMPTZ NOT NULL,
    completed_at      TIMESTAMPTZ,
    CONSTRAINT uk_course_progress UNIQUE (student_id, course_id),
    CONSTRAINT ck_course_progress_percent CHECK (percent_complete BETWEEN 0 AND 100)
);

CREATE TABLE learning_history (
    id          BIGSERIAL PRIMARY KEY,
    student_id  BIGINT      NOT NULL,
    course_id   BIGINT      NOT NULL,
    lesson_id   BIGINT,
    action      VARCHAR(30) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_learning_history_student ON learning_history (student_id, occurred_at DESC);
CREATE INDEX idx_learning_history_course ON learning_history (student_id, course_id, occurred_at DESC);

CREATE TABLE processed_events (
    event_id     VARCHAR(36) PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE outbox_events (
    id           BIGSERIAL PRIMARY KEY,
    event_id     VARCHAR(36)  NOT NULL,
    topic        VARCHAR(100) NOT NULL,
    event_key    VARCHAR(100),
    payload      TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    published_at TIMESTAMPTZ,
    attempts     INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT uk_outbox_event_id UNIQUE (event_id)
);

CREATE INDEX idx_outbox_pending ON outbox_events (id) WHERE published_at IS NULL;
