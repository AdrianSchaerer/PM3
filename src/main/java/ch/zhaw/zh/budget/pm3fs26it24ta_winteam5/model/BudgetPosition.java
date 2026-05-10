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

    private String category;
    private BigDecimal targetAmount;

    public BudgetPosition(String category, BigDecimal targetAmount) {
        this.category = category;
        this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getTargetAmount() { return targetAmount; }
    public void setTargetAmount(BigDecimal targetAmount) {
        this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO;
    }

    @Override
    public String toString() {
        return category + ": CHF " + targetAmount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
