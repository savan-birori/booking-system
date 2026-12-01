package org.digitalwallet.wallets.wallet;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletService service;
    private final String internalToken;
    public WalletController(WalletService service, @Value("${security.internal-service-token:}") String internalToken) {
        this.service = service; this.internalToken = internalToken;
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public WalletDtos.WalletResponse create(@AuthenticationPrincipal Jwt jwt) { return service.create(jwt.getSubject()); }
    @GetMapping public List<WalletDtos.WalletResponse> list(@AuthenticationPrincipal Jwt jwt) { return service.list(jwt.getSubject()); }
    @GetMapping("/{walletId}")
    public WalletDtos.WalletResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String walletId) { return service.get(walletId, jwt.getSubject()); }
    @GetMapping("/{walletId}/balance")
    public WalletDtos.BalanceResponse balance(@AuthenticationPrincipal Jwt jwt, @PathVariable String walletId) { return service.balance(walletId, jwt.getSubject()); }
    @PatchMapping("/{walletId}/status")
    public WalletDtos.WalletResponse status(@AuthenticationPrincipal Jwt jwt, @PathVariable String walletId,
            @Valid @RequestBody WalletDtos.StatusRequest request) { return service.changeStatus(walletId, jwt.getSubject(), request.status()); }

    @PostMapping("/internal/initial") @ResponseStatus(HttpStatus.CREATED)
    public WalletDtos.WalletResponse createInitial(@RequestHeader(value="X-Service-Token", required=false) String token,
            @Valid @RequestBody InitialWalletRequest request) {
        requireInternalToken(token); return service.createInitial(request.ownerUserId());
    }
    @GetMapping("/internal/{walletId}")
    public WalletDtos.InternalWalletResponse getInternal(@RequestHeader(value="X-Service-Token", required=false) String token,
            @PathVariable String walletId) { requireInternalToken(token); return service.getInternal(walletId); }
    @DeleteMapping("/internal/initial/{ownerUserId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeInitial(@RequestHeader(value="X-Service-Token", required=false) String token, @PathVariable String ownerUserId) {
        requireInternalToken(token); service.removeInitial(ownerUserId);
    }
    @PostMapping("/internal/{walletId}/operations")
    public WalletDtos.OperationResponse operation(@RequestHeader(value="X-Service-Token", required=false) String token,
            @PathVariable String walletId, @Valid @RequestBody WalletDtos.OperationRequest request) {
        requireInternalToken(token); return service.apply(walletId, request);
    }
    private void requireInternalToken(String supplied) {
        if (internalToken.isBlank() || supplied == null || !MessageDigest.isEqual(internalToken.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid service credential");
    }
    public record InitialWalletRequest(@jakarta.validation.constraints.NotBlank String ownerUserId) {}
}
