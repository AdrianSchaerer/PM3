package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Types of a financial transaction in BudgetPlan.
 *
 * <p>Distinguishes between expenses (payments out) and income (receipts in).
 * UC-02 uses only {@link #EXPENSE}; UC-03 (future) will use {@link #INCOME}.</p>
 */
public enum TransactionType {

    /** Financial expense – money flows out of the club. */
    EXPENSE,

    /** Financial income – money flows into the club. */
    INCOME
}
