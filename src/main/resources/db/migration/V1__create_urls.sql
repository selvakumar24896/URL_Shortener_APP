-- Create path only (story ID 2). Taken from docs/LLD/schema.sql.
-- The clicks table belongs to the redirect/stats stories and is added by a later migration.
-- Flyway runs each migration in a transaction, so no BEGIN/COMMIT here.

CREATE SEQUENCE url_code_seq
    AS BIGINT
    MINVALUE 1
    START WITH 1
    INCREMENT BY 1
    MAXVALUE 3521614606207  -- 62^7 - 1: the largest value that base62-encodes to 7 characters
    NO CYCLE;

CREATE TABLE urls (
    sequence_value    BIGINT        NOT NULL,
    code              VARCHAR(7)    COLLATE "C" NOT NULL,
    original_url      VARCHAR(2048) NOT NULL,
    expires_at        TIMESTAMPTZ   NULL,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    secret_token_hash VARCHAR(64)   NOT NULL,

    CONSTRAINT urls_pk PRIMARY KEY (sequence_value),
    CONSTRAINT urls_code_key UNIQUE (code),
    CONSTRAINT urls_code_format_chk CHECK (code ~ '^[0-9A-Za-z]{7}$'),
    CONSTRAINT urls_expires_after_created_chk CHECK (expires_at IS NULL OR expires_at > created_at)
);
