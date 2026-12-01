package org.digitalwallet.transactions.transfer;

import java.util.List;

public final class AdminReportDtos {
    private AdminReportDtos() {}
    public record TypeSummary(String type, long transactionCount, long completedVolumeMinor) {}
    public record DaySummary(String day, long completedCount, long completedVolumeMinor) {}
    public record RecentTransaction(String reference, String type, String status, long amountMinor,
            String currency, String category, String createdAt) {}
    public record Overview(long totalTransactions, long completedTransactions, long openTransactions,
            long unsuccessfulTransactions, long completedVolumeMinor, List<TypeSummary> byType,
            List<DaySummary> last30Days, List<RecentTransaction> recentTransactions) {}
}
