package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A single line item within a budget plan (category + target amount).
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPosition {

    /** Financial category name for this position. */
    private String category;

    /** Planned target amount for this category; never {@code null} (defaults to zero). */
    private BigDecimal targetAmount;

    /**
     * Creates a new budget position.
     *
     * @param category     financial category name
     * @param targetAmount planned target amount; {@code null} is treated as zero
     */
    public BudgetPosition(String category, BigDecimal targetAmount) {
        this.category = category;
        this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO;
    }

    /**
     * Returns the category name for this position.
     *
     * @return financial category name
     */
    public String getCategory() { return category; }

    /**
     * Sets the category name for this position.
     *
     * @param category financial category name
     */
    public void setCategory(String category) { this.category = category; }

    /**
     * Returns the planned target amount for this category.
     *
     * @return planned amount; never {@code null}
     */
    public BigDecimal getTargetAmount() { return targetAmount; }

    /**
     * Sets the planned target amount.
     *
     * @param targetAmount new target amount; {@code null} is treated as zero
     */
    public void setTargetAmount(BigDecimal targetAmount) {
        this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO;
    }

    /**
     * Returns a human-readable representation showing the category and formatted CHF amount.
     *
     * @return string in the format {@code "category: CHF amount"}
     */
    @Override
    public String toString() {
        return category + ": CHF " + targetAmount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
