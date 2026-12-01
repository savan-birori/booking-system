package org.digitalwallet.wallets.wallet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class WalletRepository {
    private final JdbcTemplate jdbc;
    public WalletRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private final RowMapper<WalletDtos.WalletResponse> walletMapper = (rs, row) -> mapWallet(rs);

    public void insert(String id, String ownerId, String number) {
        jdbc.update("INSERT INTO wallet(id,owner_user_id,wallet_number,currency,balance_minor,status) VALUES(?,?,?,'KES',0,'ACTIVE')", id, ownerId, number);
    }
    public void insertPrimary(String id, String ownerId, String number) {
        jdbc.update("INSERT INTO wallet(id,owner_user_id,wallet_number,currency,balance_minor,status,primary_owner_user_id) VALUES(?,?,?,'KES',0,'ACTIVE',?)", id, ownerId, number, ownerId);
    }
    public Optional<WalletDtos.WalletResponse> findPrimary(String ownerId) {
        return jdbc.query("SELECT id,wallet_number,currency,balance_minor,status,created_at,updated_at FROM wallet WHERE primary_owner_user_id=?", walletMapper, ownerId)
                .stream().findFirst();
    }
    public Optional<WalletDtos.InternalWalletResponse> findInternal(String walletId) {
        return jdbc.query("SELECT id,owner_user_id,currency,balance_minor,status FROM wallet WHERE id=?",
                (rs, row) -> new WalletDtos.InternalWalletResponse(rs.getString("id"), rs.getString("owner_user_id"),
                        rs.getString("currency"), rs.getLong("balance_minor"), rs.getString("status")), walletId).stream().findFirst();
    }
    public List<WalletDtos.WalletResponse> findByOwner(String ownerId) {
        return jdbc.query("SELECT id,wallet_number,currency,balance_minor,status,created_at,updated_at FROM wallet WHERE owner_user_id=? ORDER BY created_at,id", walletMapper, ownerId);
    }
    public Optional<WalletDtos.WalletResponse> findByIdAndOwner(String walletId, String ownerId) {
        return jdbc.query("SELECT id,wallet_number,currency,balance_minor,status,created_at,updated_at FROM wallet WHERE id=? AND owner_user_id=?", walletMapper, walletId, ownerId)
                .stream().findFirst();
    }
    public WalletRecord lockById(String walletId) {
        return jdbc.query("SELECT id,owner_user_id,currency,balance_minor,status,version FROM wallet WHERE id=? FOR UPDATE",
                rs -> rs.next() ? new WalletRecord(rs.getString("id"), rs.getString("owner_user_id"), rs.getString("currency"),
                        rs.getLong("balance_minor"), rs.getString("status"), rs.getLong("version")) : null, walletId);
    }
    public int updateStatus(String walletId, String ownerId, String status) {
        return jdbc.update("UPDATE wallet SET status=?,version=version+1 WHERE id=? AND owner_user_id=? AND status<>'CLOSED'", status, walletId, ownerId);
    }
    public void applyBalance(String walletId, long balance, long oldVersion) {
        int updated = jdbc.update("UPDATE wallet SET balance_minor=?,version=version+1 WHERE id=? AND version=?", balance, walletId, oldVersion);
        if (updated != 1) throw new IllegalStateException("Wallet version changed while locked");
    }
    public Optional<WalletDtos.OperationResponse> findOperation(String key) {
        return jdbc.query("SELECT id,wallet_id,operation_key,operation_type,amount_minor,resulting_balance_minor,currency,created_at FROM wallet_operation WHERE operation_key=?",
                (rs, row) -> mapOperation(rs), key).stream().findFirst();
    }
    public void insertOperation(String id, String walletId, WalletDtos.OperationRequest request, long balance, String currency) {
        jdbc.update("INSERT INTO wallet_operation(id,wallet_id,operation_key,operation_type,amount_minor,resulting_balance_minor) VALUES(?,?,?,?,?,?)",
                id, walletId, request.operationKey(), request.operationType(), request.amountMinor(), balance);
    }
    public int removeEmptyInitialWallet(String ownerId) {
        return jdbc.update("DELETE FROM wallet WHERE primary_owner_user_id=? AND balance_minor=0 AND NOT EXISTS (SELECT 1 FROM wallet_operation WHERE wallet_id=wallet.id)", ownerId);
    }
    private static WalletDtos.WalletResponse mapWallet(ResultSet rs) throws SQLException {
        return new WalletDtos.WalletResponse(rs.getString("id"), rs.getString("wallet_number"), rs.getString("currency"),
                rs.getLong("balance_minor"), rs.getString("status"), rs.getTimestamp("created_at").toInstant().toString(),
                rs.getTimestamp("updated_at").toInstant().toString());
    }
    private static WalletDtos.OperationResponse mapOperation(ResultSet rs) throws SQLException {
        return new WalletDtos.OperationResponse(rs.getString("id"), rs.getString("wallet_id"), rs.getString("operation_key"),
                rs.getString("operation_type"), rs.getLong("amount_minor"), rs.getLong("resulting_balance_minor"),
                rs.getString("currency"), rs.getTimestamp("created_at").toInstant().toString());
    }
    public record WalletRecord(String id, String ownerId, String currency, long balanceMinor, String status, long version) {}
}
