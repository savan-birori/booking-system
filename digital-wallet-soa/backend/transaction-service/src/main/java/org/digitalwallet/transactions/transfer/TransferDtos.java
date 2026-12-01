package org.digitalwallet.transactions.transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class TransferDtos {
    private TransferDtos() {}
    public record TransferRequest(@NotBlank String sourceWalletId, @NotBlank String recipientWalletId,
            @Positive long amountMinor,
            @jakarta.validation.constraints.Pattern(regexp="GROCERIES|BILLS|TRANSPORT|SHOPPING|FOOD|HEALTH|EDUCATION|ENTERTAINMENT|OTHER") String category,
            @Size(max=255) String description) {
        public TransferRequest(String sourceWalletId, String recipientWalletId, long amountMinor, String description) {
            this(sourceWalletId, recipientWalletId, amountMinor, "OTHER", description);
        }
    }
    public record TransactionResponse(String reference, String type, String status, String sourceWalletId,
            String recipientWalletId, long amountMinor, String currency, String description, String category, String createdAt, String completedAt) {
        public TransactionResponse(String reference, String type, String status, String sourceWalletId,
                String recipientWalletId, long amountMinor, String currency, String description, String createdAt, String completedAt) {
            this(reference, type, status, sourceWalletId, recipientWalletId, amountMinor, currency, description, "OTHER", createdAt, completedAt);
        }
    }
    public record TransactionPage(List<TransactionResponse> items, int limit, int offset, long totalElements) {}
    public record InternalWallet(String id, String ownerUserId, String currency, long balanceMinor, String status) {}
    public record WalletOperationRequest(String operationKey, String operationType, long amountMinor) {}
    public record WalletOperationResponse(String operationId, String walletId, String operationKey,
            String operationType, long amountMinor, long resultingBalanceMinor, String currency, String createdAt) {}
}
