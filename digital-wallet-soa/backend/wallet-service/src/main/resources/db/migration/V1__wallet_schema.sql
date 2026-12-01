CREATE TABLE wallet (
  id CHAR(36) NOT NULL PRIMARY KEY,
  owner_user_id CHAR(36) NOT NULL,
  wallet_number VARCHAR(32) NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'KES',
  balance_minor BIGINT NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  version BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_wallet_number UNIQUE(wallet_number),
  CONSTRAINT ck_wallet_balance CHECK(balance_minor >= 0),
  CONSTRAINT ck_wallet_status CHECK(status IN ('ACTIVE','FROZEN','CLOSED')),
  INDEX ix_wallet_owner_status(owner_user_id,status)
) ENGINE=InnoDB;
CREATE TABLE wallet_operation (
  id CHAR(36) NOT NULL PRIMARY KEY,
  wallet_id CHAR(36) NOT NULL,
  operation_key VARCHAR(100) NOT NULL,
  operation_type VARCHAR(20) NOT NULL,
  amount_minor BIGINT NOT NULL,
  resulting_balance_minor BIGINT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_wallet_operation_key UNIQUE(operation_key),
  CONSTRAINT fk_operation_wallet FOREIGN KEY(wallet_id) REFERENCES wallet(id),
  CONSTRAINT ck_operation_amount CHECK(amount_minor > 0),
  CONSTRAINT ck_operation_type CHECK(operation_type IN ('CREDIT','DEBIT','RESERVE','RELEASE')),
  INDEX ix_operation_wallet_time(wallet_id,created_at)
) ENGINE=InnoDB;
