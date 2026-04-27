package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.time.LocalDate;

/**
 * Data model for a financial transaction of a club.
 *
 * <p>A transaction represents either an expense or income recorded by a club
 * member. Transactions are immutable in the sense that they must never be
 * physically deleted — use {@link TransactionStatus#CANCELLED} to void one.</p>
 *
 * <p>CSV persistence:
 * {@code id,amount,date,category,description,memberId,type,budgetPlanId,status,eventId,receiptId}</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.0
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

    /** Lifecycle status of this transaction. Defaults to {@link TransactionStatus#OPEN}. */
    private TransactionStatus status;

    /** Optional ID of the event this transaction belongs to; empty if unassigned. */
    private String eventId;

    /** Optional ID of the receipt attached to this transaction; empty if none. */
    private String receiptId;

    /**
     * Creates a new transaction with an auto-generated UUID and OPEN status.
     *
     * @param amount      amount in CHF (must be &gt; 0)
     * @param date        date of the transaction
     * @param category    category name
     * @param description optional free-text note
     * @param memberId    ID of the recording member
     * @param type        EXPENSE or INCOME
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
        this.status = TransactionStatus.OPEN;
        this.eventId = "";
        this.receiptId = "";
    }

    /**
     * Creates a transaction with an existing ID (used when loading from CSV).
     *
     * @param id          existing UUID
     * @param amount      amount in CHF
     * @param date        date of the transaction
     * @param category    category name
     * @param description optional free-text note
     * @param memberId    ID of the recording member
     * @param type        EXPENSE or INCOME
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
        this.status = TransactionStatus.OPEN;
        this.eventId = "";
        this.receiptId = "";
    }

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

    public String getBudgetPlanId() { return budgetPlanId != null ? budgetPlanId : ""; }
    public void setBudgetPlanId(String budgetPlanId) {
        this.budgetPlanId = budgetPlanId != null ? budgetPlanId : "";
    }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) {
        this.status = status != null ? status : TransactionStatus.OPEN;
    }

    public String getEventId() { return eventId != null ? eventId : ""; }
    public void setEventId(String eventId) { this.eventId = eventId != null ? eventId : ""; }

    public String getReceiptId() { return receiptId != null ? receiptId : ""; }
    public void setReceiptId(String receiptId) { this.receiptId = receiptId != null ? receiptId : ""; }

    @Override
    public String toString() {
        return "Transaction{id='" + getId() + "', amount=" + amount
                + ", date=" + date + ", category='" + category
                + "', type=" + type + ", status=" + status + "}";
    }
}
