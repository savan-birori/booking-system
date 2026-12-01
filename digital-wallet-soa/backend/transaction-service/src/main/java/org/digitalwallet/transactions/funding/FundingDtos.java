package org.digitalwallet.transactions.funding;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.digitalwallet.transactions.transfer.TransferDtos;

public final class FundingDtos {
    private FundingDtos() {}
    public record FundingRequest(@NotBlank String walletId, @Positive long amountMinor,
            @NotBlank @Pattern(regexp="SIMULATED_SUCCESS|SIMULATED_DECLINE") String paymentMethod,
            @Pattern(regexp="GROCERIES|BILLS|TRANSPORT|SHOPPING|FOOD|HEALTH|EDUCATION|ENTERTAINMENT|OTHER") String category,
            @Size(max=255) String description) {
        public FundingRequest(String walletId, long amountMinor, String paymentMethod, String description) {
            this(walletId, amountMinor, paymentMethod, "OTHER", description);
        }
    }
    public record PaymentSimulationRequest(String transactionId, String direction, String paymentMethod, long amountMinor, String currency) {}
    public record PaymentResponse(String id, String transactionId, String direction, String paymentMethod,
            String status, String providerReference, long amountMinor, String currency, String failureCode) {}
    public record FundingResponse(TransferDtos.TransactionResponse transaction, PaymentResponse payment) {}
}
