ALTER TABLE notification ADD COLUMN event_key VARCHAR(120) NULL;
UPDATE notification SET event_key = CONCAT('legacy-', id) WHERE event_key IS NULL;
ALTER TABLE notification MODIFY event_key VARCHAR(120) NOT NULL;
ALTER TABLE notification ADD CONSTRAINT uq_notification_event_key UNIQUE(event_key);
