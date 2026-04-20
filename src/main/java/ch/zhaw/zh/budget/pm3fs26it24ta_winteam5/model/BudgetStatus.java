package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Lifecycle status of a budget plan.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public enum BudgetStatus {

    PENDING("Ausstehend"),
    APPROVED("Genehmigt"),
    REJECTED("Abgelehnt");

    private final String displayName;

    BudgetStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
