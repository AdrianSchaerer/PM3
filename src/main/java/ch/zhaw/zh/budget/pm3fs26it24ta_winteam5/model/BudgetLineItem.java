package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Represents a single line item (budget allocation for a category) in a budget plan.
 * Used in the budget submission dialog.
 */
public class BudgetLineItem {
    private String category;
    private double amount;

    public BudgetLineItem(String category, double amount) {
        this.category = category;
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    @Override
    public String toString() {
        return category + " (CHF " + String.format("%.2f", amount) + ")";
    }
}

