package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Immutable form data for a new budget plan submission.
 *
 * <p>Carries all values entered by the cashier in the budget dialog and is passed to
 * {@link ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service.BudgetPlanService#submitBudgetPlan(BudgetPlanSubmission)}.</p>
 *
 * @param planName    human-readable title of the new budget plan
 * @param startDate   first day of the budget period
 * @param endDate     last day of the budget period
 * @param note        optional free-text comment from the submitter
 * @param submittedAt exact timestamp of the submission
 * @param allocations map from category name to planned amount (only categories with amount &gt; 0)
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public record BudgetPlanSubmission(
        String planName,
        LocalDate startDate,
        LocalDate endDate,
        String note,
        LocalDateTime submittedAt,
        Map<String, BigDecimal> allocations) {
}

