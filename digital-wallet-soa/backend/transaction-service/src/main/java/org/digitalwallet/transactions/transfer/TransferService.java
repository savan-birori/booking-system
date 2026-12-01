package org.digitalwallet.transactions.transfer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.digitalwallet.transactions.notification.NotificationOperationsClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TransferService {
    private final TransactionRepository repository;
    private final WalletOperationsClient walletClient;
    private final NotificationOperationsClient notifications;
    public TransferService(TransactionRepository repository, WalletOperationsClient walletClient, NotificationOperationsClient notifications) {
        this.repository = repository; this.walletClient = walletClient; this.notifications = notifications;
    }

    public TransferDtos.TransactionResponse transfer(String userId, String idempotencyKey, TransferDtos.TransferRequest request) {
        String key = idempotencyKey.trim();
        if (request.sourceWalletId().equals(request.recipientWalletId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source and recipient wallets must differ");
        String hash = requestHash(userId, request);
        var previous = repository.findIdempotency(userId, key);
        if (previous.isPresent()) {
            if (!matchesRequestHash(previous.get().requestHash(), hash, userId, request)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was reused with a different request");
            return ownedTransaction(previous.get().reference(), userId);
        }
        TransferDtos.InternalWallet source = walletClient.getWallet(request.sourceWalletId());
        TransferDtos.InternalWallet recipient = walletClient.getWallet(request.recipientWalletId());
        validateWallets(userId, source, recipient);

        String id = UUID.randomUUID().toString();
        String reference = "TXN-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        try { repository.createPending(id, reference, userId, recipient.ownerUserId(), request, hash, userId, key); }
        catch (DuplicateKeyException duplicate) {
            var duplicateKey = repository.findIdempotency(userId, key)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Could not reserve this idempotency key"));
            if (!matchesRequestHash(duplicateKey.requestHash(), hash, userId, request)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was reused with a different request");
            return ownedTransaction(duplicateKey.reference(), userId);
        }

        String debitKey = reference + ":SOURCE";
        try {
            walletClient.apply(source.id(), debitKey, "DEBIT", request.amountMinor());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()) {
                repository.markFailed(id, "SOURCE_REJECTED");
                notifications.notify(reference + ":sender:failed", userId, "TRANSFER_FAILED", "Transfer could not be completed",
                        "Your transfer of KES " + format(request.amountMinor()) + " could not be completed.", reference);
                return ownedTransaction(reference, userId);
            }
            if (!retryOperation(source.id(), debitKey, "DEBIT", request.amountMinor())) {
                repository.markProcessing(id, "SOURCE_RESULT_UNKNOWN");
                return ownedTransaction(reference, userId);
            }
        } catch (RuntimeException ex) {
            if (!retryOperation(source.id(), debitKey, "DEBIT", request.amountMinor())) {
                repository.markProcessing(id, "SOURCE_RESULT_UNKNOWN");
                return ownedTransaction(reference, userId);
            }
        }

        String creditKey = reference + ":RECIPIENT";
        try {
            walletClient.apply(recipient.id(), creditKey, "CREDIT", request.amountMinor());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()) return compensate(id, reference, userId, source.id(), request, "RECIPIENT_REJECTED");
            if (!retryOperation(recipient.id(), creditKey, "CREDIT", request.amountMinor())) {
                repository.markProcessing(id, "RECIPIENT_RESULT_UNKNOWN");
                return ownedTransaction(reference, userId);
            }
        } catch (RuntimeException ex) {
            if (!retryOperation(recipient.id(), creditKey, "CREDIT", request.amountMinor())) {
                repository.markProcessing(id, "RECIPIENT_RESULT_UNKNOWN");
                return ownedTransaction(reference, userId);
            }
        }

        repository.completeTransfer(id, request);
        notifications.notify(reference + ":sender:completed", userId, "TRANSFER_SENT", "Transfer sent",
                "You sent KES " + format(request.amountMinor()) + " to another wallet.", reference);
        notifications.notify(reference + ":recipient:completed", recipient.ownerUserId(), "TRANSFER_RECEIVED", "Money received",
                "You received KES " + format(request.amountMinor()) + " in your wallet.", reference);
        return ownedTransaction(reference, userId);
    }

    public TransferDtos.TransactionResponse get(String reference, String userId) { return ownedTransaction(reference, userId); }
    public java.util.List<TransferDtos.TransactionResponse> history(String userId, int limit, int offset) {
        return repository.findHistory(userId, limit, offset);
    }
    public TransferDtos.TransactionPage searchHistory(String userId, int limit, int offset,
            String type, String status, String query, String sortBy, String direction) {
        var items = repository.searchHistory(userId, limit, offset, type, status, query, sortBy, direction);
        long total = repository.countHistory(userId, type, status, query);
        return new TransferDtos.TransactionPage(items, limit, offset, total);
    }
    private TransferDtos.TransactionResponse compensate(String id, String reference, String userId, String sourceWallet,
            TransferDtos.TransferRequest request, String failureCode) {
        try {
            walletClient.apply(sourceWallet, reference + ":COMPENSATE", "RELEASE", request.amountMinor());
            repository.recordReversal(id, request, failureCode);
            notifications.notify(reference + ":sender:reversed", userId, "TRANSFER_FAILED", "Transfer was reversed",
                    "Your transfer of KES " + format(request.amountMinor()) + " was reversed and returned to your wallet.", reference);
        } catch (RuntimeException compensationFailure) {
            repository.markProcessing(id, "COMPENSATION_RESULT_UNKNOWN");
        }
        return ownedTransaction(reference, userId);
    }
    private boolean retryOperation(String walletId, String key, String type, long amount) {
        try { walletClient.apply(walletId, key, type, amount); return true; }
        catch (RuntimeException ignored) { return false; }
    }
    private void validateWallets(String userId, TransferDtos.InternalWallet source, TransferDtos.InternalWallet recipient) {
        if (!source.ownerUserId().equals(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source wallet not found");
        if (!"ACTIVE".equals(source.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Source wallet is not active");
        if (!"ACTIVE".equals(recipient.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Recipient wallet is not active");
        if (!source.currency().equals(recipient.currency()) || !"KES".equals(source.currency()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Wallet currencies do not match");
    }
    private TransferDtos.TransactionResponse ownedTransaction(String reference, String userId) {
        return repository.findOwned(reference, userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }
    private String requestHash(String user, TransferDtos.TransferRequest request) {
        String canonical = user + "|" + request.sourceWalletId() + "|" + request.recipientWalletId() + "|" +
                request.amountMinor() + "|" + (request.category() == null ? "OTHER" : request.category()) + "|" +
                (request.description() == null ? "" : request.description().trim());
        return sha256(canonical);
    }
    private boolean matchesRequestHash(String stored, String current, String user, TransferDtos.TransferRequest request) {
        if (stored.equals(current)) return true;
        if (request.category() != null && !"OTHER".equals(request.category())) return false;
        String legacy = user + "|" + request.sourceWalletId() + "|" + request.recipientWalletId() + "|" +
                request.amountMinor() + "|" + (request.description() == null ? "" : request.description().trim());
        return stored.equals(sha256(legacy));
    }
    private String sha256(String canonical) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 is unavailable", ex); }
    }
    private String format(long amountMinor) { return java.math.BigDecimal.valueOf(amountMinor, 2).toPlainString(); }
}
