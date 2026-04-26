package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.util.List;

/**
 * Immutable dashboard data for the finance overview.
 */
public record BudgetDashboardSnapshot(
        String planName,
        String period,
        double totalBudget,
        double totalSpent,
        double availableBudget,
        int openRequests,
        List<BudgetCategoryProgress> categoryProgresses) {
}

