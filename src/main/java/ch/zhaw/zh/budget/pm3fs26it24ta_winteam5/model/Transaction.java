package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.time.LocalDate;

/**
 * Data model for a financial transaction of a club.
 *
 * <p>A transaction represents either an expense or income recorded
 * by a club member. The class is kept as a POJO (Plain Old Java Object)
 * so it can be used independently of JavaFX.</p>
 *
 * <p>CSV persistence: {@code id,amount,date,category,description,memberId,type}</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */

public class Transaction extends BaseModel {

    /** Amount in CHF (always positive; the type determines the direction). */
    private double amount;

    /** Date of the transaction. */
    private LocalDate date;

    /**
     * Category of the transaction.
     * Predefined values: Events, Material, Marketing, Verpflegung, Sonstiges.
     */
    private String category;

    /** Optional description / note for the transaction. */
    private String description;

    /** ID of the club member who recorded the transaction. */
    private String memberId;

    /** Type of the transaction (EXPENSE or INCOME). */
    private TransactionType type;

    /** ID of the budget plan this expense is assigned to; empty string if unassigned. */
    private String budgetPlanId;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates a new transaction with an auto-generated UUID.
     *
     * @param amount      amount in CHF (must be &gt; 0)
     * @param date        date of the transaction
     * @param category    category (e.g. "Events")
     * @param description optional description
     * @param memberId    ID of the recording member
     * @param type        transaction type (EXPENSE or INCOME)
     */
    public Transaction(double amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type) {
        super();
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.budgetPlanId = "";
    }

    /**
     * Creates a transaction with an existing ID (e.g., when loading from CSV).
     *
     * @param id          existing transaction ID
     * @param amount      amount in CHF (must be &gt; 0)
     * @param date        date of the transaction
     * @param category    category (e.g. "Events")
     * @param description optional description
     * @param memberId    ID of the recording member
     * @param type        transaction type (EXPENSE or INCOME)
     */
    public Transaction(String id, double amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type) {
        super(id);
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.budgetPlanId = "";
    }

    // -------------------------------------------------------------------------
    // Getters / Setters
    // -------------------------------------------------------------------------

    /** @return amount in CHF */
    public double getAmount() { return amount; }

    /** @param amount new amount in CHF */
    public void setAmount(double amount) { this.amount = amount; }

    /** @return date of the transaction */
    public LocalDate getDate() { return date; }

    /** @param date new date */
    public void setDate(LocalDate date) { this.date = date; }

    /** @return category of the transaction */
    public String getCategory() { return category; }

    /** @param category new category */
    public void setCategory(String category) { this.category = category; }

    /** @return optional description */
    public String getDescription() { return description; }

    /** @param description new description */
    public void setDescription(String description) { this.description = description; }

    /** @return ID of the recording member */
    public String getMemberId() { return memberId; }

    /** @param memberId new member ID */
    public void setMemberId(String memberId) { this.memberId = memberId; }

    /** @return transaction type (EXPENSE / INCOME) */
    public TransactionType getType() { return type; }

    /** @param type new transaction type */
    public void setType(TransactionType type) { this.type = type; }

    /** @return ID of the assigned budget plan, or empty string if none */
    public String getBudgetPlanId() { return budgetPlanId != null ? budgetPlanId : ""; }

    /** @param budgetPlanId ID of the budget plan, or empty string to clear */
    public void setBudgetPlanId(String budgetPlanId) { this.budgetPlanId = budgetPlanId != null ? budgetPlanId : ""; }

    @Override
    public String toString() {
        return "Transaction{id='" + getId() + "', amount=" + amount
                + ", date=" + date + ", category='" + category
                + "', type=" + type + "}";
    }
}
