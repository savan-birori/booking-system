package org.digitalwallet.payments.processing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SimulatedPaymentProcessor {
    private final PaymentRepository repository;
    public SimulatedPaymentProcessor(PaymentRepository repository) { this.repository = repository; }

    @Transactional
    public PaymentDtos.PaymentResponse simulate(PaymentDtos.SimulationRequest request) {
        String direction = request.direction().trim().toUpperCase(Locale.ROOT);
        String method = request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!List.of("DEPOSIT", "WITHDRAWAL").contains(direction)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment direction");
        if (!List.of("SIMULATED_SUCCESS", "SIMULATED_DECLINE").contains(method)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported simulated payment method");
        var normalized = new PaymentDtos.SimulationRequest(request.transactionId(), direction, method, request.amountMinor(), request.currency().trim().toUpperCase(Locale.ROOT));
        String requestHash = requestHash(normalized);
        var prior = repository.findByTransactionId(normalized.transactionId());
        if (prior.isPresent()) {
            if (!requestHash.equals(prior.get().requestHash())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment transaction ID was reused for a different request");
            return prior.get().payment();
        }
        String status = "SIMULATED_DECLINE".equals(method) ? "FAILED" : "SUCCEEDED";
        String reference = "SIM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase(Locale.ROOT);
        try {
            repository.insert(normalized, status, reference, "FAILED".equals(status) ? "SIMULATED_DECLINE" : null, requestHash);
        } catch (DuplicateKeyException duplicate) {
            return repository.findByTransactionId(normalized.transactionId())
                    .filter(existing -> requestHash.equals(existing.requestHash())).map(PaymentRepository.StoredPayment::payment)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Payment transaction ID was reused"));
        }
        return repository.findByTransactionId(normalized.transactionId()).orElseThrow().payment();
    }

    public void reverse(String transactionId) {
        if (repository.reverse(transactionId) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Successful payment not found for reversal");
    }
    private String requestHash(PaymentDtos.SimulationRequest request) {
        String canonical = request.transactionId()+"|"+request.direction()+"|"+request.paymentMethod()+"|"+request.amountMinor()+"|"+request.currency();
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 is unavailable", ex); }
    }
}
