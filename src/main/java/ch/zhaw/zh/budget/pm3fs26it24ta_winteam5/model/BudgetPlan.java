package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a budget plan submitted by a treasurer for president approval.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPlan extends BaseModel {

    private String title;
    private String event;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<BudgetPosition> positions;
    private BudgetStatus status;
    private String createdBy;
    /** Username of the president or admin who approved/rejected this plan. */
    private String reviewedBy;
    private String reviewComment;

    public BudgetPlan(String title, String event, LocalDate startDate, LocalDate endDate) {
        super();
        this.title = title;
        this.event = event;
        this.startDate = startDate;
        this.endDate = endDate;
        this.positions = new ArrayList<>();
        this.status = BudgetStatus.PENDING;
        this.createdBy = "";
        this.reviewedBy = "";
        this.reviewComment = "";
    }

    public BudgetPlan(String id, String title, String event, LocalDate startDate, LocalDate endDate,
                      List<BudgetPosition> positions, BudgetStatus status, String createdBy) {
        super(id);
        this.title = title;
        this.event = event;
        this.startDate = startDate;
        this.endDate = endDate;
        this.positions = positions != null ? positions : new ArrayList<>();
        this.status = status;
        this.createdBy = createdBy;
        this.reviewedBy = "";
        this.reviewComment = "";
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public List<BudgetPosition> getPositions() { return positions; }
    public void setPositions(List<BudgetPosition> positions) { this.positions = positions; }

    public BudgetStatus getStatus() { return status; }
    public void setStatus(BudgetStatus status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getReviewedBy() { return reviewedBy != null ? reviewedBy : ""; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy != null ? reviewedBy : ""; }

    public String getReviewComment() { return reviewComment != null ? reviewComment : ""; }
    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment != null ? reviewComment : ""; }

    public BigDecimal computeTotal() {
        return positions.stream()
                .map(position -> position.getTargetAmount())
                .reduce(BigDecimal.ZERO, (left, right) -> left.add(right));
    }

    @Override
    public String toString() {
        return title + " (" + status.getDisplayName() + ")";
    }
}
