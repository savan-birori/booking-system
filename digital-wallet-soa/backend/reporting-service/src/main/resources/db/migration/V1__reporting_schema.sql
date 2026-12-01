CREATE TABLE transaction_daily_summary (
  summary_date DATE NOT NULL,
  currency CHAR(3) NOT NULL,
  transaction_type VARCHAR(20) NOT NULL,
  transaction_count BIGINT NOT NULL DEFAULT 0,
  total_amount_minor BIGINT NOT NULL DEFAULT 0,
  failed_count BIGINT NOT NULL DEFAULT 0,
  refreshed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY(summary_date,currency,transaction_type),
  CONSTRAINT ck_summary_type CHECK(transaction_type IN ('DEPOSIT','WITHDRAWAL','TRANSFER')),
  CONSTRAINT ck_summary_counts CHECK(transaction_count >= 0 AND total_amount_minor >= 0 AND failed_count >= 0)
) ENGINE=InnoDB;
