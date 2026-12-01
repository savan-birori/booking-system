package org.digitalwallet.wallets.wallet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class WalletServiceTest {
    private WalletRepository repository;
    private WalletService service;
    @BeforeEach void setUp() { repository = mock(WalletRepository.class); service = new WalletService(repository); }

    @Test void balanceReadIsOwnerScoped() {
        when(repository.findByIdAndOwner("w1", "u1")).thenReturn(Optional.of(wallet("w1", "u1", 2400, "ACTIVE")));
        var balance = service.balance("w1", "u1");
        assertEquals(2400, balance.balanceMinor());
        verify(repository).findByIdAndOwner("w1", "u1");
    }

    @Test void missingWalletForAnotherOwnerIsNotFound() {
        when(repository.findByIdAndOwner("w1", "u2")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.get("w1", "u2")).getStatusCode().value());
    }

    @Test void debitLocksChecksAndRecordsOperation() {
        var request = new WalletDtos.OperationRequest("tx-1-debit", "DEBIT", 700);
        when(repository.findOperation("tx-1-debit")).thenReturn(Optional.empty(), Optional.of(operation("w1", request, 300)));
        when(repository.lockById("w1")).thenReturn(new WalletRepository.WalletRecord("w1", "u1", "KES", 1000, "ACTIVE", 2));
        var result = service.apply("w1", request);
        assertEquals(300, result.resultingBalanceMinor());
        verify(repository).applyBalance("w1", 300, 2);
        verify(repository).insertOperation(anyString(), eq("w1"), eq(request), eq(300L), eq("KES"));
    }

    @Test void debitRejectsInsufficientFunds() {
        when(repository.findOperation("tx-2")).thenReturn(Optional.empty());
        when(repository.lockById("w1")).thenReturn(new WalletRepository.WalletRecord("w1", "u1", "KES", 50, "ACTIVE", 0));
        assertEquals(422, assertThrows(ResponseStatusException.class, () -> service.apply("w1",
                new WalletDtos.OperationRequest("tx-2", "DEBIT", 51))).getStatusCode().value());
        verify(repository, never()).applyBalance(anyString(), anyLong(), anyLong());
    }

    @Test void repeatedOperationReturnsOriginalResultWithoutSecondBalanceChange() {
        var operation = new WalletDtos.OperationResponse("op1", "w1", "tx-3", "CREDIT", 100, 100, "KES", "now");
        when(repository.findOperation("tx-3")).thenReturn(Optional.of(operation));
        assertSame(operation, service.apply("w1", new WalletDtos.OperationRequest("tx-3", "CREDIT", 100)));
        verify(repository, never()).lockById(anyString());
    }

    private static WalletDtos.WalletResponse wallet(String id, String ownerId, long balance, String status) {
        return new WalletDtos.WalletResponse(id, "WLT123", "KES", balance, status, "now", "now");
    }
    private static WalletDtos.OperationResponse operation(String walletId, WalletDtos.OperationRequest request, long balance) {
        return new WalletDtos.OperationResponse("op1", walletId, request.operationKey(), request.operationType(), request.amountMinor(), balance, "KES", "now");
    }
}
