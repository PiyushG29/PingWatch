ALTER TABLE monitors ADD COLUMN priority TINYINT NOT NULL DEFAULT 1 AFTER url;
UPDATE monitors SET priority = CASE WHEN interval_seconds <= 60 THEN 1 WHEN interval_seconds <= 300 THEN 2 ELSE 3 END;
ALTER TABLE monitors ADD CONSTRAINT chk_monitors_priority CHECK (priority BETWEEN 1 AND 3);
