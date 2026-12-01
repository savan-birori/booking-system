CREATE TABLE payment (
  id CHAR(36) NOT NULL PRIMARY KEY,
  transaction_id CHAR(36) NOT NULL,
  direction VARCHAR(12) NOT NULL,
  provider VARCHAR(40) NOT NULL DEFAULT 'SIMULATED',
  provider_reference VARCHAR(100) NULL,
  status VARCHAR(16) NOT NULL,
  amount_minor BIGINT NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'KES',
  failure_code VARCHAR(80) NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_payment_transaction UNIQUE(transaction_id),
  CONSTRAINT uq_provider_reference UNIQUE(provider,provider_reference),
  CONSTRAINT ck_payment_direction CHECK(direction IN ('DEPOSIT','WITHDRAWAL')),
  CONSTRAINT ck_payment_status CHECK(status IN ('PENDING','PROCESSING','SUCCEEDED','FAILED','REVERSED')),
  CONSTRAINT ck_payment_amount CHECK(amount_minor > 0),
  INDEX ix_payment_status_time(status,created_at)
) ENGINE=InnoDB;
