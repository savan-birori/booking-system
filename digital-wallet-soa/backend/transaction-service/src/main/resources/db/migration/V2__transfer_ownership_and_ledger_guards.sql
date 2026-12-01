ALTER TABLE financial_transaction ADD COLUMN sender_user_id CHAR(36) NULL;
ALTER TABLE financial_transaction ADD COLUMN recipient_user_id CHAR(36) NULL;
CREATE INDEX ix_transaction_sender_user_time ON financial_transaction(sender_user_id, created_at);
CREATE INDEX ix_transaction_recipient_user_time ON financial_transaction(recipient_user_id, created_at);
CREATE TRIGGER ledger_entry_no_update BEFORE UPDATE ON ledger_entry FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ledger entries are append-only';
CREATE TRIGGER ledger_entry_no_delete BEFORE DELETE ON ledger_entry FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ledger entries are append-only';
