package org.digitalwallet.transactions.transfer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransferService service;
    public TransactionController(TransferService service) { this.service = service; }
    @PostMapping("/transfer")
    public ResponseEntity<TransferDtos.TransactionResponse> transfer(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max=100) String idempotencyKey,
            @Valid @RequestBody TransferDtos.TransferRequest request) {
        var result = service.transfer(jwt.getSubject(), idempotencyKey, request);
        HttpStatus status = "PROCESSING".equals(result.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result);
    }
    @GetMapping
    public java.util.List<TransferDtos.TransactionResponse> history(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="50") @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue="0") @Min(0) int offset) {
        return service.history(jwt.getSubject(), limit, offset);
    }
    @GetMapping("/search")
    public TransferDtos.TransactionPage search(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="10") @Min(1) @Max(50) int limit,
            @RequestParam(defaultValue="0") @Min(0) int offset,
            @RequestParam(required=false) @Pattern(regexp="TRANSFER|DEPOSIT|WITHDRAWAL") String type,
            @RequestParam(required=false) @Pattern(regexp="PENDING|PROCESSING|COMPLETED|FAILED|REVERSED") String status,
            @RequestParam(required=false) @Size(max=80) String q,
            @RequestParam(defaultValue="createdAt") @Pattern(regexp="createdAt|amountMinor") String sortBy,
            @RequestParam(defaultValue="DESC") @Pattern(regexp="ASC|DESC") String direction) {
        return service.searchHistory(jwt.getSubject(), limit, offset, type, status, q, sortBy, direction);
    }
    @GetMapping("/{reference}")
    public TransferDtos.TransactionResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return service.get(reference, jwt.getSubject());
    }
}
