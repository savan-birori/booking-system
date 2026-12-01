package org.digitalwallet.payments.processing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class PaymentDtos {
    private PaymentDtos() {}
    public record SimulationRequest(@NotBlank String transactionId, @NotBlank String direction,
            @NotBlank @Size(max=32) String paymentMethod, @Positive long amountMinor, @NotBlank String currency) {}
    public record PaymentResponse(String id, String transactionId, String direction, String paymentMethod,
            String status, String providerReference, long amountMinor, String currency, String failureCode) {}
}
