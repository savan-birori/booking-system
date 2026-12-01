package org.digitalwallet.reporting;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("Africa/Nairobi");
    private final ReportingDataClient dataClient;
    public ReportService(ReportingDataClient dataClient) { this.dataClient = dataClient; }

    public ReportDtos.CustomerSummary customerSummary(String jwt) {
        List<ReportDtos.Wallet> wallets = dataClient.wallets(jwt);
        Set<String> walletIds = new HashSet<>();
        long balance = 0;
        for (var wallet : wallets) { walletIds.add(wallet.id()); balance = Math.addExact(balance, wallet.balanceMinor()); }

        List<ReportDtos.Transaction> all = dataClient.transactions(jwt);
        List<ReportDtos.Transaction> relevant = new ArrayList<>();
        YearMonth currentMonth = YearMonth.now(REPORT_ZONE);
        Map<YearMonth, MonthTotals> monthTotals = new HashMap<>();
        Map<String, CategoryTotals> categoryTotals = new HashMap<>();
        for (int i = 5; i >= 0; i--) monthTotals.put(currentMonth.minusMonths(i), new MonthTotals());
        long received = 0, sent = 0, currentVolume = 0, currentCount = 0;

        for (var transaction : all) {
            boolean incoming = ("DEPOSIT".equals(transaction.type()) || "TRANSFER".equals(transaction.type()))
                    && walletIds.contains(transaction.recipientWalletId());
            boolean outgoing = ("WITHDRAWAL".equals(transaction.type()) || "TRANSFER".equals(transaction.type()))
                    && walletIds.contains(transaction.sourceWalletId());
            if (!incoming && !outgoing) continue;
            relevant.add(transaction);
            if (!"COMPLETED".equals(transaction.status()) || transaction.createdAt() == null) continue;
            YearMonth month;
            try { month = YearMonth.from(Instant.parse(transaction.createdAt()).atZone(REPORT_ZONE)); }
            catch (RuntimeException ignored) { continue; }
            if (incoming) received = Math.addExact(received, transaction.amountMinor());
            if (outgoing) sent = Math.addExact(sent, transaction.amountMinor());
            MonthTotals totals = monthTotals.get(month);
            if (totals != null) {
                totals.count++;
                if (incoming) totals.received = Math.addExact(totals.received, transaction.amountMinor());
                if (outgoing) totals.sent = Math.addExact(totals.sent, transaction.amountMinor());
            }
            if (month.equals(currentMonth)) {
                currentVolume = Math.addExact(currentVolume, transaction.amountMinor());
                currentCount++;
                if (outgoing) {
                    String category = transaction.category() == null || transaction.category().isBlank()
                            ? "OTHER" : transaction.category();
                    CategoryTotals categoryTotal = categoryTotals.computeIfAbsent(category, ignored -> new CategoryTotals());
                    categoryTotal.amountMinor = Math.addExact(categoryTotal.amountMinor, transaction.amountMinor());
                    categoryTotal.count++;
                }
            }
        }

        List<ReportDtos.MonthSummary> monthly = new ArrayList<>();
        monthTotals.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> monthly.add(
                new ReportDtos.MonthSummary(entry.getKey().toString(), entry.getValue().received,
                        entry.getValue().sent, entry.getValue().count)));
        List<ReportDtos.Transaction> recent = relevant.stream().limit(10).toList();
        List<ReportDtos.CategorySummary> categories = categoryTotals.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new ReportDtos.CategorySummary(entry.getKey(), entry.getValue().amountMinor, entry.getValue().count))
                .toList();
        return new ReportDtos.CustomerSummary(balance, received, sent, currentVolume, currentCount, monthly, categories, recent);
    }

    public ReportDtos.AdminOverview adminOverview(String jwt) { return dataClient.adminOverview(jwt); }

    private static final class MonthTotals { private long received; private long sent; private long count; }
    private static final class CategoryTotals { private long amountMinor; private long count; }
}
