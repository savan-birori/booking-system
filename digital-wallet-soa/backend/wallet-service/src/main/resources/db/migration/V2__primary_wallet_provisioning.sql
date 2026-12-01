ALTER TABLE wallet ADD COLUMN primary_owner_user_id CHAR(36) NULL;
ALTER TABLE wallet ADD CONSTRAINT uq_wallet_primary_owner UNIQUE(primary_owner_user_id);
