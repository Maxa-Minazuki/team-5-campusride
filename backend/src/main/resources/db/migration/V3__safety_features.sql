-- Safety features: complaints about trip participants, public share links, Telegram notifications.

CREATE TABLE complaints (
    id          BIGSERIAL PRIMARY KEY,
    trip_id     BIGINT      NOT NULL REFERENCES trips (id),
    reporter_id BIGINT      NOT NULL REFERENCES users (id),
    reported_id BIGINT      NOT NULL REFERENCES users (id),
    reason      VARCHAR(30) NOT NULL
        CHECK (reason IN ('UNSAFE_DRIVING', 'NO_SHOW', 'RUDE_BEHAVIOUR', 'FRAUD', 'OTHER')),
    comment     VARCHAR(500),
    status      VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    CONSTRAINT uq_complaints_once UNIQUE (trip_id, reporter_id, reported_id),
    CONSTRAINT chk_complaints_not_self CHECK (reporter_id <> reported_id)
);
CREATE INDEX idx_complaints_status ON complaints (status, created_at DESC);
CREATE INDEX idx_complaints_reported ON complaints (reported_id);

-- Unguessable token that lets a passenger show the trip to a friend without logging in.
ALTER TABLE trips ADD COLUMN share_token VARCHAR(32) UNIQUE;

-- Telegram: chat id after the user linked the bot, one-time code used for linking.
ALTER TABLE users ADD COLUMN telegram_chat_id BIGINT UNIQUE;
ALTER TABLE users ADD COLUMN telegram_link_code VARCHAR(32) UNIQUE;
