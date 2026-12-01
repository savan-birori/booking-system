package org.digitalwallet.transactions.funding;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.digitalwallet.transactions.notification.NotificationOperationsClient;
import org.digitalwallet.transactions.transfer.TransactionRepository;
import org.digitalwallet.transactions.transfer.TransferDtos;
import org.digitalwallet.transactions.transfer.WalletOperationsClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FundingService {
    private final TransactionRepository repository;
    private final WalletOperationsClient walletClient;
    private final PaymentOperationsClient paymentClient;
    private final NotificationOperationsClient notifications;
    public FundingService(TransactionRepository repository, WalletOperationsClient walletClient, PaymentOperationsClient paymentClient,
            NotificationOperationsClient notifications) {
        this.repository = repository; this.walletClient = walletClient; this.paymentClient = paymentClient; this.notifications = notifications;
    }

    public FundingDtos.FundingResponse deposit(String userId, String key, FundingDtos.FundingRequest request) {
        return execute(userId, key, request, "DEPOSIT");
    }
    public FundingDtos.FundingResponse withdraw(String userId, String key, FundingDtos.FundingRequest request) {
        return execute(userId, key, request, "WITHDRAWAL");
    }
    private FundingDtos.FundingResponse execute(String userId, String rawKey, FundingDtos.FundingRequest request, String direction) {
        String key = rawKey.trim();
        String hash = requestHash(userId, direction, request);
        var prior = repository.findIdempotency(userId, key);
        if (prior.isPresent()) {
            if (!matchesRequestHash(prior.get().requestHash(), hash, userId, direction, request)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was reused with a different request");
            return new FundingDtos.FundingResponse(repository.findOwned(prior.get().reference(), userId).orElseThrow(), null);
        }
        TransferDtos.InternalWallet wallet = walletClient.getWallet(request.walletId());
        if (!wallet.ownerUserId().equals(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found");
        if (!"ACTIVE".equals(wallet.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet is not active");
        if (!"KES".equals(wallet.currency())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported wallet currency");
        String id = UUID.randomUUID().toString();
        String reference = "TXN-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        try { repository.createFundingPending(id, reference, userId, direction, request, hash, key); }
        catch (DuplicateKeyException duplicate) {
            var existing = repository.findIdempotency(userId, key)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key conflict"));
            if (!matchesRequestHash(existing.requestHash(), hash, userId, direction, request)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was reused with a different request");
            return new FundingDtos.FundingResponse(repository.findOwned(existing.reference(), userId).orElseThrow(), null);
        }

        String walletOperationKey = reference + ":" + direction;
        if ("WITHDRAWAL".equals(direction)) {
            try { walletClient.apply(wallet.id(), walletOperationKey, "DEBIT", request.amountMinor()); }
            catch (RestClientResponseException ex) {
                if (ex.getStatusCode().is4xxClientError()) return failed(id, reference, userId, "WALLET_REJECTED", direction, request.amountMinor());
                if (!retryWallet(wallet.id(), walletOperationKey, "DEBIT", request.amountMinor())) return processing(id, reference, userId, "WALLET_RESULT_UNKNOWN");
            } catch (RuntimeException ex) {
                if (!retryWallet(wallet.id(), walletOperationKey, "DEBIT", request.amountMinor())) return processing(id, reference, userId, "WALLET_RESULT_UNKNOWN");
            }
        }

        FundingDtos.PaymentResponse payment;
        try { payment = paymentClient.simulate(id, direction, request.paymentMethod(), request.amountMinor()); }
        catch (RuntimeException ex) {
            return processing(id, reference, userId, "PAYMENT_RESULT_UNKNOWN");
        }
        if (!"SUCCEEDED".equals(payment.status())) {
            if ("WITHDRAWAL".equals(direction)) {
                try {
                    walletClient.apply(wallet.id(), reference + ":COMPENSATE", "RELEASE", request.amountMinor());
                    repository.markFailed(id, payment.failureCode());
                    notifyFunding(userId, direction, reference, request.amountMinor(), false);
                } catch (RuntimeException compensationFailure) { repository.markProcessing(id, "COMPENSATION_RESULT_UNKNOWN"); }
                return response(reference, userId, payment);
            }
            repository.markFailed(id, payment.failureCode());
            notifyFunding(userId, direction, reference, request.amountMinor(), false);
            return response(reference, userId, payment);
        }

        if ("DEPOSIT".equals(direction)) {
            String creditKey = reference + ":DEPOSIT";
            try { walletClient.apply(wallet.id(), creditKey, "CREDIT", request.amountMinor()); }
            catch (RestClientResponseException ex) {
                if (ex.getStatusCode().is4xxClientError()) return reverseDeposit(id, reference, userId, payment);
                if (!retryWallet(wallet.id(), creditKey, "CREDIT", request.amountMinor())) return processing(id, reference, userId, "WALLET_RESULT_UNKNOWN", payment);
            } catch (RuntimeException ex) {
                if (!retryWallet(wallet.id(), creditKey, "CREDIT", request.amountMinor())) return processing(id, reference, userId, "WALLET_RESULT_UNKNOWN", payment);
            }
            repository.completeDeposit(id, wallet.id(), request.amountMinor());
            notifyFunding(userId, direction, reference, request.amountMinor(), true);
        } else {
            repository.completeWithdrawal(id, wallet.id(), request.amountMinor());
            notifyFunding(userId, direction, reference, request.amountMinor(), true);
        }
        return response(reference, userId, payment);
    }
    private FundingDtos.FundingResponse reverseDeposit(String id, String reference, String userId, FundingDtos.PaymentResponse payment) {
        try {
            paymentClient.reverse(id); repository.markFailed(id, "WALLET_REJECTED_PAYMENT_REVERSED");
            notifyFunding(userId, "DEPOSIT", reference, payment.amountMinor(), false);
        }
        catch (RuntimeException ex) { repository.markProcessing(id, "PAYMENT_REVERSAL_UNKNOWN"); }
        return response(reference, userId, payment);
    }
    private FundingDtos.FundingResponse failed(String id, String reference, String userId, String reason, String direction, long amount) {
        repository.markFailed(id, reason); notifyFunding(userId, direction, reference, amount, false); return response(reference, userId, null);
    }
    private FundingDtos.FundingResponse processing(String id, String reference, String userId, String reason) {
        repository.markProcessing(id, reason); return response(reference, userId, null);
    }
    private FundingDtos.FundingResponse processing(String id, String reference, String userId, String reason, FundingDtos.PaymentResponse payment) {
        repository.markProcessing(id, reason); return response(reference, userId, payment);
    }
    private FundingDtos.FundingResponse response(String reference, String userId, FundingDtos.PaymentResponse payment) {
        return new FundingDtos.FundingResponse(repository.findOwned(reference, userId).orElseThrow(), payment);
    }
    private boolean retryWallet(String walletId, String key, String type, long amount) {
        try { walletClient.apply(walletId, key, type, amount); return true; } catch (RuntimeException ignored) { return false; }
    }
    private String requestHash(String userId, String direction, FundingDtos.FundingRequest request) {
        String canonical = userId+"|"+direction+"|"+request.walletId()+"|"+request.amountMinor()+"|"+
                request.paymentMethod()+"|"+(request.category()==null?"OTHER":request.category())+"|"+
                (request.description()==null?"":request.description().trim());
        return sha256(canonical);
    }
    private boolean matchesRequestHash(String stored, String current, String userId, String direction, FundingDtos.FundingRequest request) {
        if (stored.equals(current)) return true;
        if (request.category() != null && !"OTHER".equals(request.category())) return false;
        String legacy = userId+"|"+direction+"|"+request.walletId()+"|"+request.amountMinor()+"|"+
                request.paymentMethod()+"|"+(request.description()==null?"":request.description().trim());
        return stored.equals(sha256(legacy));
    }
    private String sha256(String canonical) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 is unavailable", ex); }
    }
    private void notifyFunding(String userId, String direction, String reference, long amountMinor, boolean success) {
        String action = "DEPOSIT".equals(direction) ? "deposit" : "withdrawal";
        String result = success ? "completed" : "failed";
        String amount = java.math.BigDecimal.valueOf(amountMinor, 2).toPlainString();
        notifications.notify(reference + ":" + action + ":" + result, userId,
                (success ? "" : "FAILED_") + direction, "DEPOSIT".equals(direction)
                        ? (success ? "Deposit completed" : "Deposit failed")
                        : (success ? "Withdrawal completed" : "Withdrawal failed"),
                "Your " + action + " of KES " + amount + " " + result + ".", reference);
    }
}
