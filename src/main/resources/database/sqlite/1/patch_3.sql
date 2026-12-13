CREATE TABLE IF NOT EXISTS progress
(
    progress_key TEXT PRIMARY KEY,
    value        INTEGER NOT NULL DEFAULT 0,
    stage        INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS progress_contribution
(
    progress_key TEXT    NOT NULL,
    player_id    TEXT    NOT NULL,
    amount       INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT progress_contribution_pk
        PRIMARY KEY (progress_key, player_id)
);
