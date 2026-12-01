package org.digitalwallet.transactions.transfer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.digitalwallet.transactions.notification.NotificationOperationsClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientResponseException;

class TransferServiceTest {
    private TransactionRepository repository;
    private WalletOperationsClient walletClient;
    private TransferService service;
    private final TransferDtos.TransferRequest request = new TransferDtos.TransferRequest("source", "recipient", 750, "Lunch");

    @BeforeEach void setUp() {
        repository = mock(TransactionRepository.class); walletClient = mock(WalletOperationsClient.class);
        service = new TransferService(repository, walletClient, mock(NotificationOperationsClient.class));
        when(repository.findIdempotency("sender", "request-1")).thenReturn(Optional.empty());
        when(walletClient.getWallet("source")).thenReturn(new TransferDtos.InternalWallet("source", "sender", "KES", 2000, "ACTIVE"));
        when(walletClient.getWallet("recipient")).thenReturn(new TransferDtos.InternalWallet("recipient", "receiver", "KES", 100, "ACTIVE"));
        when(repository.findOwned(anyString(), eq("sender"))).thenReturn(Optional.of(receipt("COMPLETED")));
    }

    @Test void successfulTransferDebitsAndCreditsThenWritesTransactionLedger() {
        var result = service.transfer("sender", "request-1", request);
        assertEquals("COMPLETED", result.status());
        verify(walletClient).apply(eq("source"), contains(":SOURCE"), eq("DEBIT"), eq(750L));
        verify(walletClient).apply(eq("recipient"), contains(":RECIPIENT"), eq("CREDIT"), eq(750L));
        verify(repository).completeTransfer(anyString(), eq(request));
    }

    @Test void failedRecipientCreditTriggersCompensatingReleaseAndReversalLedger() {
        doThrow(clientError()).when(walletClient).apply(anyString(), contains(":RECIPIENT"), eq("CREDIT"), anyLong());
        when(repository.findOwned(anyString(), eq("sender"))).thenReturn(Optional.of(receipt("REVERSED")));
        var result = service.transfer("sender", "request-1", request);
        assertEquals("REVERSED", result.status());
        verify(walletClient).apply(eq("source"), contains(":COMPENSATE"), eq("RELEASE"), eq(750L));
        verify(repository).recordReversal(anyString(), eq(request), eq("RECIPIENT_REJECTED"));
        verify(repository, never()).completeTransfer(anyString(), any());
    }

    @Test void insufficientSourceBalanceFailsWithoutRecipientCredit() {
        doThrow(clientError()).when(walletClient).apply(anyString(), contains(":SOURCE"), eq("DEBIT"), anyLong());
        when(repository.findOwned(anyString(), eq("sender"))).thenReturn(Optional.of(receipt("FAILED")));
        assertEquals("FAILED", service.transfer("sender", "request-1", request).status());
        verify(repository).markFailed(anyString(), eq("SOURCE_REJECTED"));
        verify(walletClient, never()).apply(eq("recipient"), anyString(), anyString(), anyLong());
    }

    @Test void reusingKeyForSameRequestReturnsExistingTransaction() throws Exception {
        String canonical = "sender|source|recipient|750|Lunch";
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        when(repository.findIdempotency("sender", "request-1")).thenReturn(Optional.of(new TransactionRepository.IdempotencyRecord(hash, "TXN-EXISTING")));
        assertEquals("COMPLETED", service.transfer("sender", "request-1", request).status());
        verifyNoInteractions(walletClient);
    }

    @Test void changingCategoryWithAnExistingIdempotencyKeyIsRejected() throws Exception {
        String canonical = "sender|source|recipient|750|Lunch";
        String legacyHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        when(repository.findIdempotency("sender", "request-1")).thenReturn(Optional.of(
                new TransactionRepository.IdempotencyRecord(legacyHash, "TXN-EXISTING")));
        var categorized = new TransferDtos.TransferRequest("source", "recipient", 750, "FOOD", "Lunch");
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.transfer("sender", "request-1", categorized)).getStatusCode().value());
        verifyNoInteractions(walletClient);
    }

    @Test void sourceOwnershipIsCheckedBeforeCreatingTransaction() {
        when(walletClient.getWallet("source")).thenReturn(new TransferDtos.InternalWallet("source", "someone-else", "KES", 2000, "ACTIVE"));
        assertEquals(404, org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.transfer("sender", "request-1", request)).getStatusCode().value());
        verify(repository, never()).createPending(anyString(), anyString(), anyString(), anyString(), any(), anyString(), anyString(), anyString());
    }

    @Test void transactionSearchReturnsFilteredPageAndTotalCount() {
        when(repository.searchHistory("sender", 10, 0, "TRANSFER", "COMPLETED", "lunch", "createdAt", "DESC"))
                .thenReturn(java.util.List.of(receipt("COMPLETED")));
        when(repository.countHistory("sender", "TRANSFER", "COMPLETED", "lunch")).thenReturn(1L);
        var page = service.searchHistory("sender", 10, 0, "TRANSFER", "COMPLETED", "lunch", "createdAt", "DESC");
        assertEquals(1, page.items().size());
        assertEquals(1, page.totalElements());
        assertEquals(10, page.limit());
    }

    private RestClientResponseException clientError() {
        return new RestClientResponseException("Rejected", HttpStatus.UNPROCESSABLE_ENTITY, "Rejected", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
    }
    private TransferDtos.TransactionResponse receipt(String status) {
        return new TransferDtos.TransactionResponse("TXN-1", "TRANSFER", status, "source", "recipient", 750, "KES", "Lunch", "now", null);
    }
}
