package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Form data for a new budget plan submission.
 */
public record BudgetPlanSubmission(
        String planName,
        String period,
        String note,
        LocalDateTime submittedAt,
        Map<String, Double> allocations) {
}

