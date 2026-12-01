package org.digitalwallet.payments.processing;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentRepository {
    private final JdbcTemplate jdbc;
    public PaymentRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<StoredPayment> findByTransactionId(String transactionId) {
        return jdbc.query("SELECT id,transaction_id,direction,payment_method,status,provider_reference,amount_minor,currency,failure_code,request_hash FROM payment WHERE transaction_id=?",
                (rs, row) -> new StoredPayment(map(rs), rs.getString("request_hash")), transactionId).stream().findFirst();
    }
    public void insert(PaymentDtos.SimulationRequest request, String status, String reference, String failureCode, String requestHash) {
        jdbc.update("INSERT INTO payment(id,transaction_id,direction,provider,provider_reference,status,amount_minor,currency,failure_code,payment_method,request_hash) VALUES(?,?,?,'SIMULATED',?,?,?,?,?,?,?)",
                java.util.UUID.randomUUID().toString(), request.transactionId(), request.direction(), reference, status,
                request.amountMinor(), request.currency(), failureCode, request.paymentMethod(), requestHash);
    }
    public int reverse(String transactionId) {
        return jdbc.update("UPDATE payment SET status='REVERSED',failure_code='COMPENSATED',updated_at=CURRENT_TIMESTAMP(6) WHERE transaction_id=? AND status='SUCCEEDED'", transactionId);
    }
    private static PaymentDtos.PaymentResponse map(ResultSet rs) throws SQLException {
        return new PaymentDtos.PaymentResponse(rs.getString("id"), rs.getString("transaction_id"), rs.getString("direction"),
                rs.getString("payment_method"), rs.getString("status"), rs.getString("provider_reference"),
                rs.getLong("amount_minor"), rs.getString("currency"), rs.getString("failure_code"));
    }
    public record StoredPayment(PaymentDtos.PaymentResponse payment, String requestHash) {}
}
