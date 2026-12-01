CREATE TABLE financial_transaction (
  id CHAR(36) NOT NULL PRIMARY KEY,
  reference VARCHAR(40) NOT NULL,
  transaction_type VARCHAR(20) NOT NULL,
  status VARCHAR(16) NOT NULL,
  sender_wallet_id CHAR(36) NULL,
  recipient_wallet_id CHAR(36) NULL,
  amount_minor BIGINT NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'KES',
  description VARCHAR(255) NULL,
  failure_code VARCHAR(80) NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  completed_at TIMESTAMP(6) NULL,
  CONSTRAINT uq_transaction_reference UNIQUE(reference),
  CONSTRAINT ck_transaction_amount CHECK(amount_minor > 0),
  CONSTRAINT ck_transaction_type CHECK(transaction_type IN ('DEPOSIT','WITHDRAWAL','TRANSFER')),
  CONSTRAINT ck_transaction_status CHECK(status IN ('PENDING','PROCESSING','COMPLETED','FAILED','REVERSED')),
  INDEX ix_transaction_sender_time(sender_wallet_id,created_at),
  INDEX ix_transaction_recipient_time(recipient_wallet_id,created_at),
  INDEX ix_transaction_status_time(status,created_at)
) ENGINE=InnoDB;
CREATE TABLE ledger_entry (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  transaction_id CHAR(36) NOT NULL,
  wallet_id CHAR(36) NOT NULL,
  entry_type VARCHAR(8) NOT NULL,
  amount_minor BIGINT NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'KES',
  reverses_entry_id BIGINT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_ledger_transaction FOREIGN KEY(transaction_id) REFERENCES financial_transaction(id),
  CONSTRAINT fk_ledger_reversal FOREIGN KEY(reverses_entry_id) REFERENCES ledger_entry(id),
  CONSTRAINT ck_ledger_type CHECK(entry_type IN ('DEBIT','CREDIT')),
  CONSTRAINT ck_ledger_amount CHECK(amount_minor > 0),
  CONSTRAINT uq_ledger_reversal UNIQUE(reverses_entry_id),
  INDEX ix_ledger_wallet_time(wallet_id,created_at),
  INDEX ix_ledger_transaction(transaction_id)
) ENGINE=InnoDB;
CREATE TABLE idempotency_record (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  actor_user_id CHAR(36) NOT NULL,
  idempotency_key VARCHAR(100) NOT NULL,
  request_hash CHAR(64) NOT NULL,
  transaction_id CHAR(36) NULL,
  response_status SMALLINT NULL,
  response_body JSON NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  expires_at TIMESTAMP(6) NULL,
  CONSTRAINT uq_actor_idempotency UNIQUE(actor_user_id,idempotency_key),
  CONSTRAINT fk_idempotency_transaction FOREIGN KEY(transaction_id) REFERENCES financial_transaction(id),
  INDEX ix_idempotency_expiry(expires_at)
) ENGINE=InnoDB;
CREATE TABLE transaction_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  transaction_id CHAR(36) NOT NULL,
  event_type VARCHAR(60) NOT NULL,
  details JSON NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_txn_audit_transaction FOREIGN KEY(transaction_id) REFERENCES financial_transaction(id),
  INDEX ix_txn_audit_time(transaction_id,created_at)
) ENGINE=InnoDB;
