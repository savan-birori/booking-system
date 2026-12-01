CREATE TABLE auth_user (
  id CHAR(36) NOT NULL PRIMARY KEY,
  email VARCHAR(254) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(16) NOT NULL DEFAULT 'CUSTOMER',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  token_version INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_auth_user_email UNIQUE (email),
  CONSTRAINT ck_auth_user_role CHECK (role IN ('CUSTOMER','ADMIN')),
  CONSTRAINT ck_auth_user_status CHECK (status IN ('ACTIVE','LOCKED','DISABLED'))
) ENGINE=InnoDB;
CREATE TABLE password_reset_token (
  id CHAR(36) NOT NULL PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at TIMESTAMP(6) NOT NULL,
  consumed_at TIMESTAMP(6) NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_reset_token_hash UNIQUE(token_hash),
  CONSTRAINT fk_reset_user FOREIGN KEY(user_id) REFERENCES auth_user(id),
  INDEX ix_reset_user_expiry(user_id, expires_at)
) ENGINE=InnoDB;
