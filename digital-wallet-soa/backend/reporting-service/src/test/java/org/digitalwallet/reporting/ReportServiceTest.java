package org.digitalwallet.reporting;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportServiceTest {
    @Test void administratorOverviewDelegatesToTransactionService() {
        var client = mock(ReportingDataClient.class);
        var expected = new ReportDtos.AdminOverview(4, 3, 1, 0, 8_000, List.of(), List.of(), List.of());
        when(client.adminOverview("admin-jwt")).thenReturn(expected);

        var result = new ReportService(client).adminOverview("admin-jwt");

        assertSame(expected, result);
        verify(client).adminOverview("admin-jwt");
    }

    @Test void summaryAggregatesOnlyCompletedTransactionsBelongingToTheCustomer() {
        var client = mock(ReportingDataClient.class);
        when(client.wallets("jwt")).thenReturn(List.of(
                new ReportDtos.Wallet("wallet-a", "A", "KES", 8_000, "ACTIVE"),
                new ReportDtos.Wallet("wallet-b", "B", "KES", 2_500, "ACTIVE")));
        String now = Instant.now().toString();
        when(client.transactions("jwt")).thenReturn(List.of(
                tx("DEPOSIT", "COMPLETED", null, "wallet-a", 10_000, now),
                tx("TRANSFER", "COMPLETED", "wallet-a", "external-wallet", 2_000, now),
                tx("WITHDRAWAL", "COMPLETED", "wallet-b", null, 500, now),
                tx("DEPOSIT", "FAILED", null, "wallet-a", 7_000, now),
                tx("TRANSFER", "COMPLETED", "someone-else", "another-wallet", 4_000, now)));

        var summary = new ReportService(client).customerSummary("jwt");

        assertEquals(10_500, summary.totalBalanceMinor());
        assertEquals(10_000, summary.totalReceivedMinor());
        assertEquals(2_500, summary.totalSentMinor());
        assertEquals(3, summary.currentMonthTransactionCount());
        assertEquals(12_500, summary.currentMonthVolumeMinor());
        assertEquals(6, summary.monthlyStats().size());
        assertEquals(4, summary.recentTransactions().size());
        assertEquals(1, summary.categoryStats().size());
        assertEquals("OTHER", summary.categoryStats().get(0).category());
        assertEquals(2_500, summary.categoryStats().get(0).amountMinor());
        assertEquals(2, summary.categoryStats().get(0).transactionCount());
    }

    private ReportDtos.Transaction tx(String type, String status, String source, String recipient, long amount, String createdAt) {
        return new ReportDtos.Transaction("ref", type, status, source, recipient, amount, "KES", null, createdAt, createdAt);
    }
}
