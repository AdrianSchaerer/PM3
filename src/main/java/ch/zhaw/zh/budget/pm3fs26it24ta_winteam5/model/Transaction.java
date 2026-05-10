package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Data model for a financial transaction of a club.
 *
 * <p>A transaction represents either an expense or income recorded by a club
 * member. Transactions are immutable in the sense that they must never be
 * physically deleted — use {@link TransactionStatus#CANCELLED} to void one.</p>
 *
 * <p>CSV persistence:
 * {@code id,amount,date,category,description,memberId,type,budgetPlanId,status,eventId,receiptId,reviewed,reviewedBy,reviewedAt,reviewComment}</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.1
 * @since 09.03.2026
 */
public class Transaction extends BaseModel {

    /** Amount in CHF (always positive; the type determines the direction). */
    private BigDecimal amount;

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

    /** Indicates whether this transaction has been reviewed by president/admin. */
    private boolean reviewed;

    /** Username of the president/admin who reviewed this transaction. */
    private String reviewedBy;

    /** Timestamp when this transaction was reviewed. */
    private LocalDateTime reviewedAt;

    /** Optional comment entered during the review. */
    private String reviewComment;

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
    public Transaction(BigDecimal amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type) {
        super();
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.budgetPlanId = "";
        this.status = TransactionStatus.OPEN;
        this.eventId = "";
        this.receiptId = "";

        // UC-10: newly created transactions are not reviewed yet.
        this.reviewed = false;
        this.reviewedBy = "";
        this.reviewedAt = null;
        this.reviewComment = "";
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
    public Transaction(String id, BigDecimal amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type) {
        super(id);
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
        this.budgetPlanId = "";
        this.status = TransactionStatus.OPEN;
        this.eventId = "";
        this.receiptId = "";

        // UC-10: old or newly loaded transactions are not reviewed unless CSV says so.
        this.reviewed = false;
        this.reviewedBy = "";
        this.reviewedAt = null;
        this.reviewComment = "";
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount != null ? amount : BigDecimal.ZERO; }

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

    public boolean isReviewed() {
        return reviewed;
    }

    public void setReviewed(boolean reviewed) {
        this.reviewed = reviewed;
    }

    public String getReviewedBy() {
        return reviewedBy != null ? reviewedBy : "";
    }

    public void setReviewedBy(String reviewedBy) {
        this.reviewedBy = reviewedBy != null ? reviewedBy : "";
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getReviewComment() {
        return reviewComment != null ? reviewComment : "";
    }

    public void setReviewComment(String reviewComment) {
        this.reviewComment = reviewComment != null ? reviewComment : "";
    }

    @Override
    public String toString() {
        return "Transaction{id='" + getId() + "', amount=" + amount
                + ", date=" + date + ", category='" + category
                + "', type=" + type + ", status=" + status
                + ", reviewed=" + reviewed + "}";
    }
}
