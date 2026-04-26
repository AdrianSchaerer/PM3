package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * One category row in the budget overview.
 *
 * <p>Contains the planned amount and the actual spent amount so the UI can
 * render a progress bar with overspend highlighting.</p>
 */
public record BudgetCategoryProgress(String category, double plannedAmount, double actualAmount) {

    /**
     * Returns the utilization ratio actual / planned.
     *
     * @return 0.0 when planned amount is zero and no amount was spent,
     *         1.0 when planned amount is zero but spending exists,
     *         otherwise the ratio between actual and planned amount
     */
    public double utilizationRatio() {
        if (plannedAmount <= 0.0) {
            return actualAmount > 0.0 ? 1.0 : 0.0;
        }
        return actualAmount / plannedAmount;
    }

    /**
     * Indicates whether the category spent more than planned.
     *
     * @return {@code true} when the actual amount is above the budget
     */
    public boolean isOverBudget() {
        if (plannedAmount <= 0.0) {
            return actualAmount > 0.0;
        }
        return actualAmount > plannedAmount;
    }

    /**
     * Returns the remaining amount for this category.
     *
     * @return planned amount minus actual amount
     */
    public double remainingAmount() {
        return plannedAmount - actualAmount;
    }
}


