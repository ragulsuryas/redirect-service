-- Copy of the links table from link-service (V1__create_links.sql), for tests only.
-- In real environments link-service creates this table; redirect-service never does.
CREATE TABLE IF NOT EXISTS links (
    id          BIGINT       PRIMARY KEY,
    long_url    TEXT         NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ
);
