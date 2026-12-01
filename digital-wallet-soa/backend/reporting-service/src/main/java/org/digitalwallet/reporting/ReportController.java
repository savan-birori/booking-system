package org.digitalwallet.reporting;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService service;
    public ReportController(ReportService service) { this.service = service; }

    @GetMapping("/summary")
    public ReportDtos.CustomerSummary summary(@AuthenticationPrincipal Jwt jwt) {
        return service.customerSummary(jwt.getTokenValue());
    }

    @GetMapping("/admin/overview")
    public ReportDtos.AdminOverview adminOverview(@AuthenticationPrincipal Jwt jwt) {
        return service.adminOverview(jwt.getTokenValue());
    }
}
