package org.digitalwallet.transactions.transfer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.digitalwallet.transactions.funding.FundingDtos;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class TransactionRepository {
    private final JdbcTemplate jdbc;
    public TransactionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private final org.springframework.jdbc.core.RowMapper<TransferDtos.TransactionResponse> mapper = (rs, row) -> map(rs);

    @Transactional
    public void createPending(String id, String reference, String senderUser, String recipientUser,
            TransferDtos.TransferRequest request, String requestHash, String actor, String key) {
        jdbc.update("INSERT INTO financial_transaction(id,reference,transaction_type,status,sender_wallet_id,recipient_wallet_id,sender_user_id,recipient_user_id,amount_minor,currency,description,category) VALUES(?,?,'TRANSFER','PENDING',?,?,?,?,?,'KES',?,?)",
                id, reference, request.sourceWalletId(), request.recipientWalletId(), senderUser, recipientUser,
                request.amountMinor(), request.description(), category(request.category()));
        jdbc.update("INSERT INTO idempotency_record(actor_user_id,idempotency_key,request_hash,transaction_id) VALUES(?,?,?,?)",
                actor, key, requestHash, id);
        audit(id, "TRANSFER_ACCEPTED");
    }

    @Transactional
    public void createFundingPending(String id, String reference, String userId, String direction,
            FundingDtos.FundingRequest request, String requestHash, String key) {
        String type = direction.equals("DEPOSIT") ? "DEPOSIT" : "WITHDRAWAL";
        String senderWallet = type.equals("WITHDRAWAL") ? request.walletId() : null;
        String recipientWallet = type.equals("DEPOSIT") ? request.walletId() : null;
        String senderUser = type.equals("WITHDRAWAL") ? userId : null;
        String recipientUser = type.equals("DEPOSIT") ? userId : null;
        String category = type.equals("DEPOSIT") ? "INCOME" : category(request.category());
        jdbc.update("INSERT INTO financial_transaction(id,reference,transaction_type,status,sender_wallet_id,recipient_wallet_id,sender_user_id,recipient_user_id,amount_minor,currency,description,category) VALUES(?,?,?,'PENDING',?,?,?,?,?,'KES',?,?)",
                id, reference, type, senderWallet, recipientWallet, senderUser, recipientUser, request.amountMinor(), request.description(), category);
        jdbc.update("INSERT INTO idempotency_record(actor_user_id,idempotency_key,request_hash,transaction_id) VALUES(?,?,?,?)",
                userId, key, requestHash, id);
        audit(id, type + "_ACCEPTED");
    }

    public Optional<IdempotencyRecord> findIdempotency(String actor, String key) {
        return jdbc.query("SELECT i.request_hash,t.reference FROM idempotency_record i JOIN financial_transaction t ON t.id=i.transaction_id WHERE i.actor_user_id=? AND i.idempotency_key=?",
                (rs, row) -> new IdempotencyRecord(rs.getString("request_hash"), rs.getString("reference")), actor, key).stream().findFirst();
    }
    public Optional<TransferDtos.TransactionResponse> findOwned(String reference, String userId) {
        return jdbc.query("SELECT * FROM financial_transaction WHERE reference=? AND (sender_user_id=? OR recipient_user_id=?)",
                mapper, reference, userId, userId).stream().findFirst();
    }
    public List<TransferDtos.TransactionResponse> findHistory(String userId, int limit, int offset) {
        return jdbc.query("SELECT * FROM financial_transaction WHERE sender_user_id=? OR recipient_user_id=? ORDER BY created_at DESC LIMIT ? OFFSET ?",
                mapper, userId, userId, limit, offset);
    }
    public List<TransferDtos.TransactionResponse> searchHistory(String userId, int limit, int offset,
            String type, String status, String query, String sortBy, String direction) {
        StringBuilder sql = new StringBuilder("SELECT * FROM financial_transaction WHERE (sender_user_id=? OR recipient_user_id=?)");
        java.util.List<Object> args = new java.util.ArrayList<>(); args.add(userId); args.add(userId);
        if (type != null && !type.isBlank()) { sql.append(" AND transaction_type=?"); args.add(type); }
        if (status != null && !status.isBlank()) { sql.append(" AND status=?"); args.add(status); }
        if (query != null && !query.isBlank()) { sql.append(" AND (reference LIKE ? OR description LIKE ?"); String match = "%" + query.trim() + "%"; args.add(match); args.add(match); sql.append(")"); }
        String orderColumn = "amountMinor".equals(sortBy) ? "amount_minor" : "created_at";
        String orderDirection = "ASC".equalsIgnoreCase(direction) ? "ASC" : "DESC";
        sql.append(" ORDER BY ").append(orderColumn).append(' ').append(orderDirection).append(", id ASC LIMIT ? OFFSET ?");
        args.add(limit); args.add(offset);
        return jdbc.query(sql.toString(), mapper, args.toArray());
    }
    public long countHistory(String userId, String type, String status, String query) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM financial_transaction WHERE (sender_user_id=? OR recipient_user_id=?)");
        java.util.List<Object> args = new java.util.ArrayList<>(); args.add(userId); args.add(userId);
        if (type != null && !type.isBlank()) { sql.append(" AND transaction_type=?"); args.add(type); }
        if (status != null && !status.isBlank()) { sql.append(" AND status=?"); args.add(status); }
        if (query != null && !query.isBlank()) { sql.append(" AND (reference LIKE ? OR description LIKE ?)"); String match = "%" + query.trim() + "%"; args.add(match); args.add(match); }
        Long total = jdbc.queryForObject(sql.toString(), Long.class, args.toArray());
        return total == null ? 0 : total;
    }
    public AdminReportDtos.Overview adminOverview() {
        var totals = jdbc.queryForMap("SELECT COUNT(*) total_transactions, " +
                "COALESCE(SUM(CASE WHEN status='COMPLETED' THEN 1 ELSE 0 END),0) completed_transactions, " +
                "COALESCE(SUM(CASE WHEN status IN ('PENDING','PROCESSING') THEN 1 ELSE 0 END),0) open_transactions, " +
                "COALESCE(SUM(CASE WHEN status IN ('FAILED','REVERSED') THEN 1 ELSE 0 END),0) unsuccessful_transactions, " +
                "COALESCE(SUM(CASE WHEN status='COMPLETED' THEN amount_minor ELSE 0 END),0) completed_volume_minor " +
                "FROM financial_transaction");
        var byType = jdbc.query("SELECT transaction_type,COUNT(*) transaction_count, " +
                "COALESCE(SUM(amount_minor),0) completed_volume_minor FROM financial_transaction " +
                "WHERE status='COMPLETED' GROUP BY transaction_type ORDER BY transaction_type",
                (rs, row) -> new AdminReportDtos.TypeSummary(rs.getString("transaction_type"),
                        rs.getLong("transaction_count"), rs.getLong("completed_volume_minor")));
        var daily = jdbc.query("SELECT DATE(created_at) report_day,COUNT(*) transaction_count, " +
                "COALESCE(SUM(amount_minor),0) completed_volume_minor FROM financial_transaction " +
                "WHERE status='COMPLETED' AND created_at >= CURRENT_DATE - INTERVAL 29 DAY " +
                "GROUP BY DATE(created_at) ORDER BY report_day",
                (rs, row) -> new AdminReportDtos.DaySummary(rs.getDate("report_day").toLocalDate().toString(),
                        rs.getLong("transaction_count"), rs.getLong("completed_volume_minor")));
        var recent = jdbc.query("SELECT reference,transaction_type,status,amount_minor,currency,category,created_at " +
                "FROM financial_transaction ORDER BY created_at DESC,id DESC LIMIT 10",
                (rs, row) -> new AdminReportDtos.RecentTransaction(rs.getString("reference"),
                        rs.getString("transaction_type"), rs.getString("status"), rs.getLong("amount_minor"),
                        rs.getString("currency"), rs.getString("category"), rs.getTimestamp("created_at").toInstant().toString()));
        return new AdminReportDtos.Overview(((Number) totals.get("total_transactions")).longValue(),
                ((Number) totals.get("completed_transactions")).longValue(),
                ((Number) totals.get("open_transactions")).longValue(),
                ((Number) totals.get("unsuccessful_transactions")).longValue(),
                ((Number) totals.get("completed_volume_minor")).longValue(), byType, daily, recent);
    }
    public void markFailed(String id, String reason) {
        jdbc.update("UPDATE financial_transaction SET status='FAILED',failure_code=? WHERE id=? AND status IN ('PENDING','PROCESSING')", reason, id);
        audit(id, "TRANSFER_FAILED");
    }
    public void markProcessing(String id, String reason) {
        jdbc.update("UPDATE financial_transaction SET status='PROCESSING',failure_code=? WHERE id=? AND status IN ('PENDING','PROCESSING')", reason, id);
        audit(id, "TRANSFER_REQUIRES_RECONCILIATION");
    }
    @Transactional
    public void completeTransfer(String id, TransferDtos.TransferRequest request) {
        insertLedger(id, request.sourceWalletId(), null, "DEBIT", request.amountMinor(), null);
        insertLedger(id, request.recipientWalletId(), null, "CREDIT", request.amountMinor(), null);
        jdbc.update("UPDATE financial_transaction SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP(6),failure_code=NULL WHERE id=?", id);
        audit(id, "TRANSFER_COMPLETED");
    }
    @Transactional
    public void recordReversal(String id, TransferDtos.TransferRequest request, String failureCode) {
        long debitId = insertLedger(id, request.sourceWalletId(), null, "DEBIT", request.amountMinor(), null);
        insertLedger(id, request.sourceWalletId(), null, "CREDIT", request.amountMinor(), debitId);
        jdbc.update("UPDATE financial_transaction SET status='REVERSED',completed_at=CURRENT_TIMESTAMP(6),failure_code=? WHERE id=?", failureCode, id);
        audit(id, "TRANSFER_COMPENSATED");
    }
    @Transactional
    public void completeDeposit(String id, String walletId, long amount) {
        insertLedger(id, walletId, null, "CREDIT", amount, null);
        insertLedger(id, null, "00000000-0000-0000-0000-000000000001", "DEBIT", amount, null);
        jdbc.update("UPDATE financial_transaction SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP(6),failure_code=NULL WHERE id=?", id);
        audit(id, "DEPOSIT_COMPLETED");
    }
    @Transactional
    public void completeWithdrawal(String id, String walletId, long amount) {
        insertLedger(id, walletId, null, "DEBIT", amount, null);
        insertLedger(id, null, "00000000-0000-0000-0000-000000000001", "CREDIT", amount, null);
        jdbc.update("UPDATE financial_transaction SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP(6),failure_code=NULL WHERE id=?", id);
        audit(id, "WITHDRAWAL_COMPLETED");
    }
    @Transactional
    public void recordFundingReversal(String id, String walletId, long amount, String failureCode) {
        long debitId = insertLedger(id, walletId, null, "DEBIT", amount, null);
        insertLedger(id, walletId, null, "CREDIT", amount, debitId);
        jdbc.update("UPDATE financial_transaction SET status='REVERSED',completed_at=CURRENT_TIMESTAMP(6),failure_code=? WHERE id=?", failureCode, id);
        audit(id, "FUNDING_COMPENSATED");
    }
    private long insertLedger(String transactionId, String walletId, String ledgerAccountId, String type, long amount, Long reversesId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update((Connection connection) -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ledger_entry(transaction_id,wallet_id,ledger_account_id,entry_type,amount_minor,currency,reverses_entry_id) VALUES(?,?,?,?,?,'KES',?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, transactionId);
            if (walletId == null) statement.setNull(2, java.sql.Types.CHAR); else statement.setString(2, walletId);
            if (ledgerAccountId == null) statement.setNull(3, java.sql.Types.CHAR); else statement.setString(3, ledgerAccountId);
            statement.setString(4, type); statement.setLong(5, amount);
            if (reversesId == null) statement.setNull(6, java.sql.Types.BIGINT); else statement.setLong(6, reversesId);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) throw new IllegalStateException("Could not obtain ledger entry ID");
        return key.longValue();
    }
    private void audit(String id, String event) {
        jdbc.update("INSERT INTO transaction_audit_log(transaction_id,event_type) VALUES(?,?)", id, event);
    }
    private static TransferDtos.TransactionResponse map(ResultSet rs) throws SQLException {
        var created = rs.getTimestamp("created_at"); var completed = rs.getTimestamp("completed_at");
        return new TransferDtos.TransactionResponse(rs.getString("reference"), rs.getString("transaction_type"),
                rs.getString("status"), rs.getString("sender_wallet_id"), rs.getString("recipient_wallet_id"),
                rs.getLong("amount_minor"), rs.getString("currency"), rs.getString("description"), rs.getString("category"),
                created == null ? null : created.toInstant().toString(), completed == null ? null : completed.toInstant().toString());
    }
    private static String category(String value) { return value == null || value.isBlank() ? "OTHER" : value; }
    public record IdempotencyRecord(String requestHash, String reference) {}
}
