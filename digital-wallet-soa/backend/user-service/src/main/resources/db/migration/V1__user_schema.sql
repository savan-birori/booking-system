CREATE TABLE user_profile (
  id CHAR(36) NOT NULL PRIMARY KEY,
  auth_user_id CHAR(36) NOT NULL,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  phone_e164 VARCHAR(20) NULL,
  national_id_hash CHAR(64) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_profile_auth_user UNIQUE(auth_user_id),
  CONSTRAINT uq_profile_phone UNIQUE(phone_e164),
  CONSTRAINT uq_profile_national_hash UNIQUE(national_id_hash),
  CONSTRAINT ck_profile_status CHECK(status IN ('ACTIVE','SUSPENDED','CLOSED')),
  INDEX ix_profile_name(last_name, first_name)
) ENGINE=InnoDB;
CREATE TABLE audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  actor_user_id CHAR(36) NULL,
  action VARCHAR(80) NOT NULL,
  target_type VARCHAR(60) NOT NULL,
  target_id VARCHAR(80) NULL,
  details JSON NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX ix_audit_actor_time(actor_user_id, created_at),
  INDEX ix_audit_target(target_type, target_id)
) ENGINE=InnoDB;
