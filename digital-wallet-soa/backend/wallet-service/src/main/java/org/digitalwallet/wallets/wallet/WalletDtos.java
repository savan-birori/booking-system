package org.digitalwallet.wallets.wallet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class WalletDtos {
    private WalletDtos() {}
    public record WalletResponse(String id, String walletNumber, String currency, long balanceMinor,
            String status, String createdAt, String updatedAt) {}
    public record BalanceResponse(String walletId, long balanceMinor, String currency, String status) {}
    public record InternalWalletResponse(String id, String ownerUserId, String currency, long balanceMinor, String status) {}
    public record StatusRequest(@NotBlank String status) {}
    public record OperationRequest(@NotBlank @Size(max=100) String operationKey,
            @NotBlank String operationType, @Positive long amountMinor) {}
    public record OperationResponse(String operationId, String walletId, String operationKey,
            String operationType, long amountMinor, long resultingBalanceMinor, String currency, String createdAt) {}
}
