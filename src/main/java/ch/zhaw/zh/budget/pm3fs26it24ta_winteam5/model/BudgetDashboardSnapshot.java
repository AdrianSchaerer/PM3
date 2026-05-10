package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Immutable dashboard data snapshot for the finance overview.
 *
 * <p>Contains all values needed to render the KPI cards and category progress
 * rows without additional service calls.</p>
 *
 * @param planName           display name of the active budget plan
 * @param period             formatted date range of the plan
 * @param totalBudget        total planned budget across all positions
 * @param totalSpent         sum of all actual expenses within the plan
 * @param availableBudget    remaining budget ({@code totalBudget - totalSpent})
 * @param openRequests       number of budget plans with status PENDING
 * @param categoryProgresses per-category progress rows for the overview table
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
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

