-- Speakers placed in the world, the playlists themselves are part of speakers.yml
CREATE TABLE IF NOT EXISTS speaker
(
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    world    TEXT NOT NULL,
    x        REAL NOT NULL,
    y        REAL NOT NULL,
    z        REAL NOT NULL,
    yaw      REAL NOT NULL DEFAULT 0,
    playlist TEXT
);
