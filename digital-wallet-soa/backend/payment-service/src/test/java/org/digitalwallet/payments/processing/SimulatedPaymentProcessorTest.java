package org.digitalwallet.payments.processing;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class SimulatedPaymentProcessorTest {
    @Test
    void successIsRecordedAndSameRequestIsIdempotent() {
        var repository = new InMemoryPaymentRepository();
        var processor = new SimulatedPaymentProcessor(repository);
        var request = new PaymentDtos.SimulationRequest("tx-1", "DEPOSIT", "SIMULATED_SUCCESS", 1200, "KES");

        var first = processor.simulate(request);
        var replay = processor.simulate(request);

        assertEquals("SUCCEEDED", first.status());
        assertEquals(first, replay);
        assertEquals(1, repository.insertCount);
    }

    @Test
    void simulatedDeclineIsStoredAsFailure() {
        var processor = new SimulatedPaymentProcessor(new InMemoryPaymentRepository());

        var response = processor.simulate(new PaymentDtos.SimulationRequest(
                "tx-2", "WITHDRAWAL", "SIMULATED_DECLINE", 500, "KES"));

        assertEquals("FAILED", response.status());
        assertEquals("SIMULATED_DECLINE", response.failureCode());
    }

    @Test
    void transactionIdCannotBeReusedForDifferentPayment() {
        var processor = new SimulatedPaymentProcessor(new InMemoryPaymentRepository());
        processor.simulate(new PaymentDtos.SimulationRequest("tx-3", "DEPOSIT", "SIMULATED_SUCCESS", 500, "KES"));

        assertThrows(ResponseStatusException.class, () -> processor.simulate(
                new PaymentDtos.SimulationRequest("tx-3", "DEPOSIT", "SIMULATED_SUCCESS", 700, "KES")));
    }

    private static final class InMemoryPaymentRepository extends PaymentRepository {
        private final Map<String, StoredPayment> payments = new HashMap<>();
        private int insertCount;
        private InMemoryPaymentRepository() { super(null); }
        @Override public Optional<StoredPayment> findByTransactionId(String transactionId) {
            return Optional.ofNullable(payments.get(transactionId));
        }
        @Override public void insert(PaymentDtos.SimulationRequest request, String status, String reference,
                String failureCode, String requestHash) {
            insertCount++;
            var response = new PaymentDtos.PaymentResponse("payment-id", request.transactionId(), request.direction(),
                    request.paymentMethod(), status, reference, request.amountMinor(), request.currency(), failureCode);
            payments.put(request.transactionId(), new StoredPayment(response, requestHash));
        }
        @Override public int reverse(String transactionId) { return 0; }
    }
}
