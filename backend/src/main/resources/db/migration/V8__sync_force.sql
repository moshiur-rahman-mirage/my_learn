-- "Send this plan" from the desktop to a phone (docs/SYNC_PROTOCOL.md §8): a whole-plan copy
-- queued per phone until that phone's next sync acknowledges it. Only the desktop uses it; the
-- phone runs the same migrations and keeps the table empty.
CREATE TABLE sync_force (
    plan_key     TEXT NOT NULL,
    device_id    TEXT NOT NULL,
    requested_at TEXT NOT NULL,
    PRIMARY KEY (plan_key, device_id)
);
