CREATE TABLE notification (
  id CHAR(36) NOT NULL PRIMARY KEY,
  recipient_user_id CHAR(36) NOT NULL,
  notification_type VARCHAR(40) NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(500) NOT NULL,
  transaction_reference VARCHAR(40) NULL,
  read_at TIMESTAMP(6) NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX ix_notification_recipient_time(recipient_user_id,created_at),
  INDEX ix_notification_unread(recipient_user_id,read_at,created_at)
) ENGINE=InnoDB;
