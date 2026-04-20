package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * A single line item within a budget plan (category + target amount).
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPosition {

    private String category;
    private double targetAmount;

    public BudgetPosition(String category, double targetAmount) {
        this.category = category;
        this.targetAmount = targetAmount;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }

    @Override
    public String toString() {
        return category + ": CHF " + String.format("%.2f", targetAmount);
    }
}
