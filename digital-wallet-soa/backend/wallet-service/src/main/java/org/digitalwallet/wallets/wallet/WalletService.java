package org.digitalwallet.wallets.wallet;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WalletService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final WalletRepository repository;
    public WalletService(WalletRepository repository) { this.repository = repository; }

    public List<WalletDtos.WalletResponse> list(String ownerId) { return repository.findByOwner(ownerId); }
    public WalletDtos.WalletResponse get(String walletId, String ownerId) { return owned(walletId, ownerId); }
    public WalletDtos.BalanceResponse balance(String walletId, String ownerId) {
        var wallet = owned(walletId, ownerId);
        return new WalletDtos.BalanceResponse(wallet.id(), wallet.balanceMinor(), wallet.currency(), wallet.status());
    }
    public WalletDtos.WalletResponse create(String ownerId) {
        return createWallet(ownerId);
    }
    public WalletDtos.WalletResponse createInitial(String ownerId) {
        var existing = repository.findPrimary(ownerId);
        if (existing.isPresent()) return existing.get();
        try {
            String id = UUID.randomUUID().toString();
            repository.insertPrimary(id, ownerId, newWalletNumber());
            return repository.findPrimary(ownerId).orElseThrow();
        } catch (DuplicateKeyException concurrentProvision) {
            return repository.findPrimary(ownerId).orElseThrow(() -> concurrentProvision);
        }
    }
    private WalletDtos.WalletResponse createWallet(String ownerId) {
        String id = UUID.randomUUID().toString();
        String walletNumber = newWalletNumber();
        repository.insert(id, ownerId, walletNumber);
        return repository.findByIdAndOwner(id, ownerId).orElseThrow();
    }
    private String newWalletNumber() { return "WLT" + Long.toUnsignedString(RANDOM.nextLong(), 36).toUpperCase(); }
    public WalletDtos.WalletResponse changeStatus(String walletId, String ownerId, String requestedStatus) {
        String status = requestedStatus.trim().toUpperCase();
        if (!List.of("ACTIVE", "FROZEN").contains(status)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or FROZEN");
        if (repository.updateStatus(walletId, ownerId, status) != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found or closed");
        return owned(walletId, ownerId);
    }

    @Transactional
    public WalletDtos.OperationResponse apply(String walletId, WalletDtos.OperationRequest request) {
        String type = request.operationType().trim().toUpperCase();
        if (!List.of("CREDIT", "DEBIT", "RESERVE", "RELEASE").contains(type))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported wallet operation");
        WalletDtos.OperationRequest normalized = new WalletDtos.OperationRequest(request.operationKey().trim(), type, request.amountMinor());
        var previous = repository.findOperation(normalized.operationKey());
        if (previous.isPresent()) {
            var operation = previous.get();
            if (!operation.walletId().equals(walletId) || !operation.operationType().equals(type) || operation.amountMinor() != normalized.amountMinor())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Operation key was already used for a different request");
            return operation;
        }
        var wallet = repository.lockById(walletId);
        if (wallet == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found");
        if ("CLOSED".equals(wallet.status()) || (("DEBIT".equals(type) || "RESERVE".equals(type)) && !"ACTIVE".equals(wallet.status())))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Wallet is not available for this operation");
        boolean subtract = "DEBIT".equals(type) || "RESERVE".equals(type);
        if (subtract && wallet.balanceMinor() < normalized.amountMinor())
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient wallet balance");
        long balance;
        try { balance = subtract ? Math.subtractExact(wallet.balanceMinor(), normalized.amountMinor()) : Math.addExact(wallet.balanceMinor(), normalized.amountMinor()); }
        catch (ArithmeticException ex) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Wallet balance limit exceeded"); }
        repository.applyBalance(walletId, balance, wallet.version());
        repository.insertOperation(UUID.randomUUID().toString(), walletId, normalized, balance, wallet.currency());
        return repository.findOperation(normalized.operationKey()).orElseThrow();
    }

    public void removeInitial(String ownerId) { repository.removeEmptyInitialWallet(ownerId); }
    public WalletDtos.InternalWalletResponse getInternal(String walletId) {
        return repository.findInternal(walletId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
    }
    private WalletDtos.WalletResponse owned(String walletId, String ownerId) {
        return repository.findByIdAndOwner(walletId, ownerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
    }
}
