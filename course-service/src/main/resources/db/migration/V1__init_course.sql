CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_categories_name UNIQUE (name)
);

CREATE TABLE courses (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    description   TEXT,
    instructor_id BIGINT       NOT NULL,
    category_id   BIGINT REFERENCES categories (id),
    thumbnail_url VARCHAR(500),
    status        VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    published_at  TIMESTAMPTZ,
    CONSTRAINT ck_courses_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE INDEX idx_courses_status_published ON courses (status, published_at DESC);
CREATE INDEX idx_courses_instructor ON courses (instructor_id);
CREATE INDEX idx_courses_category ON courses (category_id);

CREATE TABLE sections (
    id        BIGSERIAL PRIMARY KEY,
    course_id BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    title     VARCHAR(200) NOT NULL,
    position  INTEGER      NOT NULL
);

CREATE INDEX idx_sections_course ON sections (course_id, position);

CREATE TABLE lessons (
    id               BIGSERIAL PRIMARY KEY,
    section_id       BIGINT       NOT NULL REFERENCES sections (id) ON DELETE CASCADE,
    course_id        BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    title            VARCHAR(200) NOT NULL,
    type             VARCHAR(20)  NOT NULL,
    content          TEXT,
    video_url        VARCHAR(500),
    duration_minutes INTEGER      NOT NULL DEFAULT 0,
    position         INTEGER      NOT NULL,
    preview          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_lessons_type CHECK (type IN ('VIDEO', 'TEXT', 'DOCUMENT'))
);

CREATE INDEX idx_lessons_section ON lessons (section_id, position);
CREATE INDEX idx_lessons_course ON lessons (course_id);

CREATE TABLE materials (
    id         BIGSERIAL PRIMARY KEY,
    lesson_id  BIGINT       NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    name       VARCHAR(200) NOT NULL,
    url        VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_materials_lesson ON materials (lesson_id);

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
