package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.time.LocalDate;
import java.util.UUID;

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

public class Transaction {

    /** Unique identifier of the transaction (UUID). */
    private final String id;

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
        this(UUID.randomUUID().toString(), amount, date, category, description, memberId, type);
    }

    /**
     * Full constructor – used when loading from CSV.
     *
     * @param id          existing UUID (from CSV)
     * @param amount      amount in CHF
     * @param date        date of the transaction
     * @param category    category
     * @param description optional description
     * @param memberId    ID of the member
     * @param type        transaction type
     */
    public Transaction(String id, double amount, LocalDate date, String category,
                       String description, String memberId, TransactionType type) {
        this.id = id;
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.description = description;
        this.memberId = memberId;
        this.type = type;
    }

    // -------------------------------------------------------------------------
    // Getters / Setters
    // -------------------------------------------------------------------------

    /** @return unique ID of the transaction */
    public String getId() { return id; }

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

    @Override
    public String toString() {
        return "Transaction{id='" + id + "', amount=" + amount
                + ", date=" + date + ", category='" + category
                + "', type=" + type + "}";
    }
}
