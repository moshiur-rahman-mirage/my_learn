-- A plan's subject, one of a fixed set (the knowledge map groups plans by it). NULL = not chosen yet:
-- readers then guess from the plan's name. Syncs as the plan field 'tag' (docs/SYNC_PROTOCOL.md);
-- an older peer that doesn't know the field simply ignores it.
ALTER TABLE learning_plan ADD COLUMN tag TEXT
    CHECK (tag IS NULL OR tag IN ('CS', 'MATH', 'SCIENCE', 'FINANCE', 'BUSINESS', 'LANGUAGE', 'HUMANITIES', 'OTHER'));
