package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a standing order (Dauerauftrag) — a recurring payment such as rent or insurance,
 * always linked to an approved budget plan.
 *
 * <p>CSV persistence:
 * {@code id,description,amount,category,intervalType,startDate,createdBy,active,type,lastExecuted,budgetPlanId}</p>
 *
 * @author Team 5
 * @version 2.0
 * @since 04.05.2026
 */
public class StandingOrder extends BaseModel {

    private String description;
    private BigDecimal amount;
    private String category;
    private IntervalType intervalType;
    private LocalDate startDate;
    private String createdBy;
    private boolean active;
    private TransactionType type;

    /** Date of the last generated booking; {@code null} if this order has never been executed. */
    private LocalDate lastExecuted;

    /** ID of the budget plan this standing order is assigned to. */
    private String budgetPlanId;

    public StandingOrder(String description, BigDecimal amount, String category,
                         IntervalType intervalType, LocalDate startDate,
                         String createdBy, TransactionType type, String budgetPlanId) {
        super();
        this.description = description;
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.category = category;
        this.intervalType = intervalType;
        this.startDate = startDate;
        this.createdBy = createdBy;
        this.active = true;
        this.type = type;
        this.lastExecuted = null;
        this.budgetPlanId = budgetPlanId != null ? budgetPlanId : "";
    }

    public StandingOrder(String id, String description, BigDecimal amount, String category,
                         IntervalType intervalType, LocalDate startDate,
                         String createdBy, boolean active, TransactionType type,
                         LocalDate lastExecuted, String budgetPlanId) {
        super(id);
        this.description = description;
        this.amount = amount != null ? amount : BigDecimal.ZERO;
        this.category = category;
        this.intervalType = intervalType;
        this.startDate = startDate;
        this.createdBy = createdBy;
        this.active = active;
        this.type = type;
        this.lastExecuted = lastExecuted;
        this.budgetPlanId = budgetPlanId != null ? budgetPlanId : "";
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount != null ? amount : BigDecimal.ZERO; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public IntervalType getIntervalType() { return intervalType; }
    public void setIntervalType(IntervalType intervalType) { this.intervalType = intervalType; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public LocalDate getLastExecuted() { return lastExecuted; }
    public void setLastExecuted(LocalDate lastExecuted) { this.lastExecuted = lastExecuted; }

    public String getBudgetPlanId() { return budgetPlanId != null ? budgetPlanId : ""; }
    public void setBudgetPlanId(String budgetPlanId) {
        this.budgetPlanId = budgetPlanId != null ? budgetPlanId : "";
    }

    /**
     * Returns the date on which this order will next be executed, based on
     * the last execution date and the recurrence interval.
     */
    public LocalDate computeNextExecution() {
        if (lastExecuted == null) {
            return startDate;
        }
        return switch (intervalType) {
            case WEEKLY  -> lastExecuted.plusWeeks(1);
            case MONTHLY -> lastExecuted.plusMonths(1);
            case YEARLY  -> lastExecuted.plusYears(1);
        };
    }

    @Override
    public String toString() {
        return "StandingOrder{id='" + getId() + "', description='" + description
                + "', amount=" + amount + ", interval=" + intervalType
                + ", active=" + active + ", budgetPlanId='" + budgetPlanId + "'}";
    }
}
