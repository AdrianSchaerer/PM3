package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Immutable dashboard data for the finance overview.
 */
public record BudgetDashboardSnapshot(
        String planName,
        String period,
        BigDecimal totalBudget,
        BigDecimal totalSpent,
        BigDecimal availableBudget,
        int openRequests,
        List<BudgetCategoryProgress> categoryProgresses) {
}

