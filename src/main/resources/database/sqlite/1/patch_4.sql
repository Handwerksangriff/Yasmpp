-- Items delivered to the mailbox of every player, one stack per row
CREATE TABLE IF NOT EXISTS mail_delivery
(
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    item TEXT NOT NULL
);

-- How much of a delivery a player has left in their mailbox. Without a row the player has not taken anything yet.
CREATE TABLE IF NOT EXISTS mail_receipt
(
    player_id   TEXT    NOT NULL,
    delivery_id INTEGER NOT NULL,
    remaining   INTEGER NOT NULL,
    CONSTRAINT mail_receipt_pk
        PRIMARY KEY (player_id, delivery_id)
);
