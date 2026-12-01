CREATE TABLE ledger_account (
  id CHAR(36) NOT NULL PRIMARY KEY,
  account_code VARCHAR(40) NOT NULL,
  account_type VARCHAR(20) NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'KES',
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_ledger_account_code UNIQUE(account_code),
  CONSTRAINT ck_ledger_account_type CHECK(account_type IN ('EXTERNAL','FEE','SUSPENSE'))
) ENGINE=InnoDB;
INSERT INTO ledger_account(id,account_code,account_type,currency)
VALUES('00000000-0000-0000-0000-000000000001','SIMULATED_PAYMENT_CLEARING','EXTERNAL','KES');
ALTER TABLE ledger_entry MODIFY wallet_id CHAR(36) NULL;
ALTER TABLE ledger_entry ADD COLUMN ledger_account_id CHAR(36) NULL;
ALTER TABLE ledger_entry ADD CONSTRAINT fk_ledger_account FOREIGN KEY(ledger_account_id) REFERENCES ledger_account(id);
ALTER TABLE ledger_entry ADD CONSTRAINT ck_ledger_target CHECK((wallet_id IS NULL AND ledger_account_id IS NOT NULL) OR (wallet_id IS NOT NULL AND ledger_account_id IS NULL));
