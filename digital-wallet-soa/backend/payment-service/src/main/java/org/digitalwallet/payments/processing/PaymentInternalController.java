package org.digitalwallet.payments.processing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/internal/payments")
public class PaymentInternalController {
    private final SimulatedPaymentProcessor processor;
    private final String serviceToken;
    public PaymentInternalController(SimulatedPaymentProcessor processor,
            @Value("${security.internal-service-token:}") String serviceToken) {
        this.processor = processor; this.serviceToken = serviceToken;
    }
    @PostMapping("/simulate") @ResponseStatus(HttpStatus.CREATED)
    public PaymentDtos.PaymentResponse simulate(@RequestHeader(value="X-Service-Token", required=false) String token,
            @Valid @RequestBody PaymentDtos.SimulationRequest request) {
        requireToken(token); return processor.simulate(request);
    }
    @PostMapping("/{transactionId}/reverse") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reverse(@RequestHeader(value="X-Service-Token", required=false) String token, @PathVariable String transactionId) {
        requireToken(token); processor.reverse(transactionId);
    }
    private void requireToken(String supplied) {
        if (serviceToken.isBlank() || supplied == null || !MessageDigest.isEqual(serviceToken.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid service credential");
    }
}
