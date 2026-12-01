package org.digitalwallet.transactions.transfer;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions/admin")
public class AdminTransactionReportController {
    private final TransactionRepository repository;
    public AdminTransactionReportController(TransactionRepository repository) { this.repository = repository; }

    @GetMapping("/overview")
    public AdminReportDtos.Overview overview() { return repository.adminOverview(); }
}
