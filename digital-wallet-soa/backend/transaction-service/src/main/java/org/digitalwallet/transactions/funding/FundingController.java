package org.digitalwallet.transactions.funding;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/payments")
public class FundingController {
    private final FundingService service;
    public FundingController(FundingService service) { this.service = service; }

    @PostMapping("/deposit")
    public ResponseEntity<FundingDtos.FundingResponse> deposit(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max=100) String key,
            @Valid @RequestBody FundingDtos.FundingRequest request) {
        return response(service.deposit(jwt.getSubject(), key, request));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<FundingDtos.FundingResponse> withdraw(@AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max=100) String key,
            @Valid @RequestBody FundingDtos.FundingRequest request) {
        return response(service.withdraw(jwt.getSubject(), key, request));
    }

    private ResponseEntity<FundingDtos.FundingResponse> response(FundingDtos.FundingResponse result) {
        HttpStatus status = "PROCESSING".equals(result.transaction().status()) ? HttpStatus.ACCEPTED
                : "PENDING".equals(result.transaction().status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result);
    }
}
