CREATE TABLE assessments (
    id               BIGSERIAL PRIMARY KEY,
    course_id        BIGINT       NOT NULL,
    title            VARCHAR(200) NOT NULL,
    description      VARCHAR(2000),
    duration_minutes INTEGER      NOT NULL,
    max_attempts     INTEGER      NOT NULL,
    passing_percent  INTEGER      NOT NULL,
    published        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by       BIGINT       NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_assessments_passing CHECK (passing_percent BETWEEN 1 AND 100),
    CONSTRAINT ck_assessments_attempts CHECK (max_attempts >= 1)
);

CREATE INDEX idx_assessments_course ON assessments (course_id);

CREATE TABLE questions (
    id            BIGSERIAL PRIMARY KEY,
    assessment_id BIGINT        NOT NULL REFERENCES assessments (id) ON DELETE CASCADE,
    text          VARCHAR(2000) NOT NULL,
    type          VARCHAR(20)   NOT NULL,
    points        INTEGER       NOT NULL,
    position      INTEGER       NOT NULL,
    CONSTRAINT ck_questions_type CHECK (type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE'))
);

CREATE INDEX idx_questions_assessment ON questions (assessment_id, position);

CREATE TABLE question_options (
    id          BIGSERIAL PRIMARY KEY,
    question_id BIGINT        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    text        VARCHAR(1000) NOT NULL,
    correct     BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_question_options_question ON question_options (question_id);

CREATE TABLE attempts (
    id            BIGSERIAL PRIMARY KEY,
    assessment_id BIGINT      NOT NULL REFERENCES assessments (id),
    student_id    BIGINT      NOT NULL,
    attempt_no    INTEGER     NOT NULL,
    status        VARCHAR(20) NOT NULL,
    started_at    TIMESTAMPTZ NOT NULL,
    deadline_at   TIMESTAMPTZ NOT NULL,
    submitted_at  TIMESTAMPTZ,
    score         INTEGER     NOT NULL DEFAULT 0,
    max_score     INTEGER     NOT NULL DEFAULT 0,
    percent       INTEGER     NOT NULL DEFAULT 0,
    passed        BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_attempts_no UNIQUE (assessment_id, student_id, attempt_no),
    CONSTRAINT ck_attempts_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'EXPIRED'))
);

CREATE INDEX idx_attempts_student ON attempts (student_id, id DESC);
CREATE UNIQUE INDEX uk_attempts_one_open ON attempts (assessment_id, student_id) WHERE status = 'IN_PROGRESS';

CREATE TABLE attempt_answers (
    id                  BIGSERIAL PRIMARY KEY,
    attempt_id          BIGINT       NOT NULL REFERENCES attempts (id) ON DELETE CASCADE,
    question_id         BIGINT       NOT NULL,
    selected_option_ids VARCHAR(500) NOT NULL,
    correct             BOOLEAN      NOT NULL,
    points_awarded      INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT uk_attempt_answers UNIQUE (attempt_id, question_id)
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
