package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Lifecycle status of a transaction.
 *
 * <p>Transactions are never physically deleted — they can only move to
 * {@link #CANCELLED} to preserve the audit trail.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public enum TransactionStatus {

    /** Transaction has been recorded but not yet confirmed. */
    OPEN,

    /** Transaction has been confirmed and posted to accounts. */
    BOOKED,

    /** Transaction has been voided; amount is no longer counted. */
    CANCELLED
}
