package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Types of a financial transaction in BudgetPlan.
 *
 * <p>Distinguishes between expenses (payments out) and income (receipts in).
 * UC-02 uses only {@link #EXPENSE}; UC-03 (future) will use {@link #INCOME}.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public enum TransactionType {

    /** Financial expense – money flows out of the club. */
    EXPENSE("Ausgabe"),

    /** Financial income – money flows into the club. */
    INCOME("Einnahme");

    private final String displayName;

    TransactionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
