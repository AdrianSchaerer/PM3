package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.IBudgetPlanRepository;

/**
 * Business logic for budget plan management (UC-05, UC-09).
 *
 * <p>Handles plan submission, approval/rejection, and dashboard snapshot generation.</p>
 *
 * @author Team 5
 * @version 2.0
 * @since 20.04.2026
 */
public class BudgetPlanService {

    private static final Logger LOG = Logger.getLogger(BudgetPlanService.class.getName());

    private final IBudgetPlanRepository budgetPlanRepository;

    public BudgetPlanService(IBudgetPlanRepository budgetPlanRepository) {
        this.budgetPlanRepository = budgetPlanRepository;
    }

    /**
     * Validates, persists and submits a budget plan for president approval.
     *
     * @param plan      the plan to submit
     * @param createdBy display name of the submitting user
     * @throws IllegalArgumentException if validation fails
     */
    public void submit(BudgetPlan plan, String createdBy) {
        validate(plan);
        plan.setCreatedBy(createdBy);
        plan.setStatus(BudgetStatus.PENDING);
        budgetPlanRepository.save(plan);
        notifyPresident(plan);
    }

    /**
     * Approves a pending budget plan (UC-09).
     *
     * @param plan             the plan to approve (must be PENDING)
     * @param reviewerRole     role of the user performing the action
     * @param reviewerUsername display name of the reviewer
     * @throws SecurityException     if the reviewer lacks the required role
     * @throws IllegalStateException if the plan is not in PENDING status
     */
    public void approve(BudgetPlan plan, UserRole reviewerRole, String reviewerUsername) {
        if (reviewerRole != UserRole.PRAESIDENT && reviewerRole != UserRole.ADMIN) {
            throw new SecurityException("Nur der Präsident oder Admin kann Budgetpläne genehmigen.");
        }
        if (plan.getStatus() != BudgetStatus.PENDING) {
            throw new IllegalStateException("Nur ausstehende Budgetpläne können genehmigt werden.");
        }
        plan.setStatus(BudgetStatus.APPROVED);
        plan.setReviewedBy(reviewerUsername);
        budgetPlanRepository.update(plan);
        LOG.info(() -> "Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " genehmigt.");
    }

    /**
     * Rejects a pending budget plan with a mandatory comment (UC-09).
     *
     * @param plan             the plan to reject (must be PENDING)
     * @param reviewerRole     role of the user performing the action
     * @param reviewerUsername display name of the reviewer
     * @param comment          mandatory rejection reason (must not be blank)
     * @throws SecurityException        if the reviewer lacks the required role
     * @throws IllegalArgumentException if the comment is blank
     * @throws IllegalStateException    if the plan is not in PENDING status
     */
    public void reject(BudgetPlan plan, UserRole reviewerRole, String reviewerUsername, String comment) {
        if (reviewerRole != UserRole.PRAESIDENT && reviewerRole != UserRole.ADMIN) {
            throw new SecurityException("Nur der Präsident oder Admin kann Budgetpläne ablehnen.");
        }
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Ein Kommentar ist bei Ablehnung obligatorisch.");
        }
        if (plan.getStatus() != BudgetStatus.PENDING) {
            throw new IllegalStateException("Nur ausstehende Budgetpläne können abgelehnt werden.");
        }
        plan.setStatus(BudgetStatus.REJECTED);
        plan.setReviewedBy(reviewerUsername);
        plan.setReviewComment(comment.trim());
        budgetPlanRepository.update(plan);
        LOG.info(() -> "Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " abgelehnt.");
    }

    public List<BudgetPlan> loadAll() {
        return budgetPlanRepository.findAll();
    }

    public BudgetPlan loadById(String id) {
        return budgetPlanRepository.findById(id);
    }

    /**
     * Gets a new empty submission for the current period.
     *
     * @return a BudgetPlanSubmission initialised for the current month
     */
    public BudgetPlanSubmission getActivePlan() {
        LocalDate startDate = LocalDate.now().withDayOfMonth(1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        return new BudgetPlanSubmission(
                "Budgetplan " + YearMonth.from(startDate),
                startDate,
                endDate,
                "",
                java.time.LocalDateTime.now(),
                new HashMap<>()
        );
    }

    /**
     * Submits a new budget plan from a dialog form submission.
     *
     * @param submission the form data from the budget dialog
     * @throws IllegalArgumentException if validation fails
     */
    public void submitBudgetPlan(BudgetPlanSubmission submission) {
        BudgetPlan plan = new BudgetPlan(
                submission.planName(),
                "Budgetplan",
                submission.startDate(),
                submission.endDate()
        );
        for (Map.Entry<String, BigDecimal> entry : submission.allocations().entrySet()) {
            plan.getPositions().add(new BudgetPosition(entry.getKey(), entry.getValue()));
        }
        submit(plan, "System");
    }

    /**
     * Builds a dashboard snapshot with the currently active (APPROVED) budget plan,
     * actual spending per category, and the number of open (PENDING) requests.
     *
     * @param allTransactions all transactions loaded by the caller
     * @return an immutable snapshot for the dashboard UI
     */
    public BudgetDashboardSnapshot buildDashboardSnapshot(List<Transaction> allTransactions) {
        List<BudgetPlan> allPlans = loadAll();

        // Use the most recently started approved plan as the active plan
        BudgetPlan activePlan = allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .max(java.util.Comparator.comparing(BudgetPlan::getStartDate))
                .orElse(null);

        int openRequests = (int) allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.PENDING)
                .count();

        if (activePlan == null) {
            return new BudgetDashboardSnapshot(
                    "Kein genehmigter Budgetplan",
                    "",
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                    openRequests,
                    List.of()
            );
        }

        // Filter expenses assigned to the active plan
        final String activePlanId = activePlan.getId();
        List<Transaction> planExpenses = allTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE
                        && activePlanId.equals(t.getBudgetPlanId()))
                .toList();

        BigDecimal totalBudget = activePlan.computeTotal();
        BigDecimal totalSpent = planExpenses.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = totalBudget.subtract(totalSpent);

        List<BudgetCategoryProgress> progresses = new ArrayList<>();
        for (BudgetPosition position : activePlan.getPositions()) {
                BigDecimal actual = planExpenses.stream()
                    .filter(t -> t.getCategory().equals(position.getCategory()))
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            progresses.add(new BudgetCategoryProgress(
                    position.getCategory(), position.getTargetAmount(), actual));
        }

        return new BudgetDashboardSnapshot(
                activePlan.getTitle(),
                activePlan.getStartDate().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")),
                totalBudget,
                totalSpent,
                available,
                openRequests,
                progresses
        );
    }

    public BudgetDashboardSnapshot buildDashboardSnapshotForPlan(BudgetPlan plan, List<Transaction> allTransactions) {
        int openRequests = (int) loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.PENDING)
                .count();

        final String planId = plan.getId();
        List<Transaction> planExpenses = allTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE
                        && planId.equals(t.getBudgetPlanId()))
                .toList();

        BigDecimal totalBudget = plan.computeTotal();
        BigDecimal totalSpent = planExpenses.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = totalBudget.subtract(totalSpent);

        List<BudgetCategoryProgress> progresses = new ArrayList<>();
        for (BudgetPosition position : plan.getPositions()) {
                BigDecimal actual = planExpenses.stream()
                    .filter(t -> t.getCategory().equals(position.getCategory()))
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            progresses.add(new BudgetCategoryProgress(
                    position.getCategory(), position.getTargetAmount(), actual));
        }

        return new BudgetDashboardSnapshot(
                plan.getTitle(),
                plan.getStartDate().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")),
                totalBudget,
                totalSpent,
                available,
                openRequests,
                progresses
        );
    }

    public int getApprovedThisMonthCount() {
        YearMonth currentMonth = YearMonth.now();
        return (int) loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .filter(p -> p.getStartDate() != null && YearMonth.from(p.getStartDate()).equals(currentMonth))
                .count();
    }

    private void validate(BudgetPlan plan) {
        if (plan.getTitle() == null || plan.getTitle().isBlank()) {
            throw new IllegalArgumentException("Titel darf nicht leer sein.");
        }
        if (plan.getStartDate() == null) {
            throw new IllegalArgumentException("Startdatum ist erforderlich.");
        }
        if (plan.getEndDate() == null) {
            throw new IllegalArgumentException("Enddatum ist erforderlich.");
        }
        if (plan.getEndDate().isBefore(plan.getStartDate())) {
            throw new IllegalArgumentException("Enddatum muss nach dem Startdatum liegen.");
        }
        if (plan.getPositions() == null || plan.getPositions().isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine Budgetposition ist erforderlich.");
        }
        for (BudgetPosition pos : plan.getPositions()) {
            if (pos.getCategory() == null || pos.getCategory().isBlank()) {
                throw new IllegalArgumentException("Jede Position benötigt eine Kategorie.");
            }
            if (pos.getTargetAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Alle Beträge müssen grösser als 0 sein.");
            }
        }
    }

    private void notifyPresident(BudgetPlan plan) {
        LOG.info(() -> "Präsident wurde über neuen Budgetplan '" + plan.getTitle()
                + "' (Total: CHF " + plan.computeTotal().setScale(2, RoundingMode.HALF_UP).toPlainString() + ") informiert.");
    }
}
