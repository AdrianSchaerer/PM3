package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * One category row in the budget overview.
 *
 * <p>Contains the planned amount and the actual spent amount so the UI can
 * render a progress bar with overspend highlighting.</p>
 */
public record BudgetCategoryProgress(String category, BigDecimal plannedAmount, BigDecimal actualAmount) {

    /**
     * Returns the utilization ratio actual / planned.
     *
     * @return 0.0 when planned amount is zero and no amount was spent,
     *         1.0 when planned amount is zero but spending exists,
     *         otherwise the ratio between actual and planned amount
     */
    public double utilizationRatio() {
        if (plannedAmount == null || plannedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return actualAmount != null && actualAmount.compareTo(BigDecimal.ZERO) > 0 ? 1.0 : 0.0;
        }
        if (actualAmount == null) {
            return 0.0;
        }
        return actualAmount.divide(plannedAmount, 4, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Indicates whether the category spent more than planned.
     *
     * @return {@code true} when the actual amount is above the budget
     */
    public boolean isOverBudget() {
        if (plannedAmount == null || plannedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return actualAmount != null && actualAmount.compareTo(BigDecimal.ZERO) > 0;
        }
        return actualAmount != null && actualAmount.compareTo(plannedAmount) > 0;
    }

    /**
     * Returns the remaining amount for this category.
     *
     * @return planned amount minus actual amount
     */
    public BigDecimal remainingAmount() {
        BigDecimal planned = plannedAmount != null ? plannedAmount : BigDecimal.ZERO;
        BigDecimal actual = actualAmount != null ? actualAmount : BigDecimal.ZERO;
        return planned.subtract(actual);
    }
}


