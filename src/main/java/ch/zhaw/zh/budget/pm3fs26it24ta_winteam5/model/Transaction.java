package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.time.LocalDate;

/**
 * Data model for a financial transaction of a club.
 *
 * <p>A transaction represents either an expense or income recorded
 * by a club member and is linked to a specific budget plan (project).</p>
 *
 * <p>CSV persistence: {@code id,amount,date,category,description,memberId,type,planId}</p>
 * 
 * @author Team 5
 * @version 1.1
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

    /** ID of the associated budget plan (project). */
    private String planId;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates a new transaction with an auto-generated UUID.
     *
     * @param amount      amount in CHF
     * @param date        date of the transaction
     * @param category    category
     * @param description optional description
     * @param memberId    ID of the recording member
     * @param type        transaction type
     * @param planId      ID of the associated project/plan
     */
    public Transaction(double amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type, String planId) {
        super();
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.planId = planId;
    }

    /**
     * Creates a transaction with an existing ID.
     */
    public Transaction(String id, double amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type, String planId) {
        super(id);
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.planId = planId;
    }

    // -------------------------------------------------------------------------
    // Getters / Setters
    // -------------------------------------------------------------------------

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId; }

    @Override
    public String toString() {
        return "Transaction{id='" + getId() + "', amount=" + amount
                + ", date=" + date + ", category='" + category
                + "', type=" + type + ", planId='" + planId + "'}";
    }
}
