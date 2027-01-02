package in.crafttory.crafttory_backend.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;

public record FinancialSummaryView(LocalDate from, LocalDate to, String currencyCode,
        BigDecimal collected, BigDecimal expenses, BigDecimal profitOrLoss, String outcome,
        Map<String, Long> orderCounts,
        List<CategoryTotal> expensesByCategory) {
    public record CategoryTotal(String category, BigDecimal amount) {}
}
