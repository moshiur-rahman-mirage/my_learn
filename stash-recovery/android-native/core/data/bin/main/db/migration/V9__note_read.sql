-- Notes read to the end in the phone's reading mode, at most one row per note per day. A read is a
-- learning action on both devices: it counts towards the daily goal, the streak and XP. Rows are
-- only inserted (and go with their item), and sync as entity 'noteRead' with the key
-- <item external_id>|<read_on> (docs/SYNC_PROTOCOL.md).
CREATE TABLE note_read (
    item_id INTEGER NOT NULL REFERENCES learning_item (id) ON DELETE CASCADE,
    read_on TEXT    NOT NULL, -- yyyy-MM-dd, the reader's local day
    read_at TEXT    NOT NULL, -- ISO-8601 UTC
    PRIMARY KEY (item_id, read_on)
);
CREATE INDEX ix_note_read_on ON note_read (read_on);

CREATE TRIGGER trg_sync_note_read_ins AFTER INSERT ON note_read BEGIN
    INSERT OR REPLACE INTO sync_change (entity, key, changed_at, deleted)
    SELECT 'noteRead', i.external_id || '|' || NEW.read_on, strftime('%Y-%m-%dT%H:%M:%fZ', 'now'), 0
    FROM learning_item i WHERE i.id = NEW.item_id;
END;
-- a cascade from a deleted item finds no item and logs nothing: the item's own tombstone carries it
CREATE TRIGGER trg_sync_note_read_del AFTER DELETE ON note_read BEGIN
    INSERT OR REPLACE INTO sync_change (entity, key, changed_at, deleted)
    SELECT 'noteRead', i.external_id || '|' || OLD.read_on, strftime('%Y-%m-%dT%H:%M:%fZ', 'now'), 1
    FROM learning_item i WHERE i.id = OLD.item_id;
END;
