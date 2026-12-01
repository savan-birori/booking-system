package org.digitalwallet.reporting;

import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}
    public record Wallet(String id, String walletNumber, String currency, long balanceMinor, String status) {}
    public record Transaction(String reference, String type, String status, String sourceWalletId,
            String recipientWalletId, long amountMinor, String currency, String description,
            String category, String createdAt, String completedAt) {
        public Transaction(String reference, String type, String status, String sourceWalletId,
                String recipientWalletId, long amountMinor, String currency, String description,
                String createdAt, String completedAt) {
            this(reference, type, status, sourceWalletId, recipientWalletId, amountMinor, currency, description,
                    "OTHER", createdAt, completedAt);
        }
    }
    public record MonthSummary(String month, long receivedMinor, long sentMinor, long transactionCount) {}
    public record CategorySummary(String category, long amountMinor, long transactionCount) {}
    public record CustomerSummary(long totalBalanceMinor, long totalReceivedMinor, long totalSentMinor,
            long currentMonthVolumeMinor, long currentMonthTransactionCount,
            List<MonthSummary> monthlyStats, List<CategorySummary> categoryStats, List<Transaction> recentTransactions) {}
    public record AdminTypeSummary(String type, long transactionCount, long completedVolumeMinor) {}
    public record AdminDaySummary(String day, long completedCount, long completedVolumeMinor) {}
    public record AdminRecentTransaction(String reference, String type, String status, long amountMinor,
            String currency, String category, String createdAt) {}
    public record AdminOverview(long totalTransactions, long completedTransactions, long openTransactions,
            long unsuccessfulTransactions, long completedVolumeMinor, List<AdminTypeSummary> byType,
            List<AdminDaySummary> last30Days, List<AdminRecentTransaction> recentTransactions) {}
}
