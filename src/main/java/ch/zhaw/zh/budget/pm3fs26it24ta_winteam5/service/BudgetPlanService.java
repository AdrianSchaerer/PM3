package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Business logic for budget plan submission (UC-05).
 *
 * <p>Validates the plan, sets status to {@link BudgetStatus#PENDING}, persists it,
 * and triggers a notification to the president.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPlanService {

    private static final Logger LOG = Logger.getLogger(BudgetPlanService.class.getName());

    private final BudgetPlanRepository budgetPlanRepository;

    public BudgetPlanService(BudgetPlanRepository budgetPlanRepository) {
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

    public List<BudgetPlan> loadAll() {
        return budgetPlanRepository.findAll();
    }

    public void approve(BudgetPlan plan, String reviewerUsername) {
        if (plan.getStatus() != BudgetStatus.PENDING) {
            throw new IllegalStateException("Nur ausstehende Budgetpläne können genehmigt werden.");
        }
        plan.setStatus(BudgetStatus.APPROVED);
        budgetPlanRepository.save(plan);
        LOG.info("Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " genehmigt.");
    }

    public void reject(BudgetPlan plan, String reviewerUsername, String comment) {
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Ein Kommentar ist bei Ablehnung obligatorisch.");
        }
        if (plan.getStatus() != BudgetStatus.PENDING) {
            throw new IllegalStateException("Nur ausstehende Budgetpläne können abgelehnt werden.");
        }
        plan.setStatus(BudgetStatus.REJECTED);
        budgetPlanRepository.save(plan);
        LOG.info("Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " abgelehnt: " + comment.trim());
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
            if (pos.getTargetAmount() <= 0) {
                throw new IllegalArgumentException("Alle Beträge müssen grösser als 0 sein.");
            }
        }
    }

    private void notifyPresident(BudgetPlan plan) {
        LOG.info("Präsident wurde über neuen Budgetplan '" + plan.getTitle()
                + "' (Total: CHF " + String.format("%.2f", plan.computeTotal()) + ") informiert.");
    }

    /**
     * Gets the active (current) budget plan submission for editing.
     *
     * @return a BudgetPlanSubmission with the current period and empty allocations if no active plan exists
     */
    public BudgetPlanSubmission getActivePlan() {
        // For now, return a new empty submission for the current month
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
     * Submits a new budget plan from a form submission.
     *
     * @param submission the form data from the budget dialog
     * @throws IllegalArgumentException if validation fails
     */
    public void submitBudgetPlan(BudgetPlanSubmission submission) {
        // Convert submission form data to BudgetPlan
        BudgetPlan plan = new BudgetPlan(
                submission.planName(),
                "Budgetplan",
                submission.startDate(),
                submission.endDate()
        );

        // Convert allocations map to BudgetPositions
        for (Map.Entry<String, Double> entry : submission.allocations().entrySet()) {
            BudgetPosition position = new BudgetPosition(entry.getKey(), entry.getValue());
            plan.getPositions().add(position);
        }

        submit(plan, "System");
    }

    /**
     * Builds a dashboard snapshot with current budget status and category progress.
     *
     * @return a snapshot containing KPIs and category progress bars
     */
    public BudgetDashboardSnapshot buildDashboardSnapshot() {
        List<BudgetPlan> allPlans = loadAll();

        // Find the most recent PENDING plan
        BudgetPlan activePlan = allPlans.stream()
            .filter(p -> p.getStatus() == BudgetStatus.PENDING)
            .findFirst()
            .orElse(null);

        if (activePlan == null) {
            // No active plan, return empty snapshot
            return new BudgetDashboardSnapshot(
                    "Kein Budgetplan aktiv",
                    "",
                    0.0,
                    0.0,
                    0.0,
                    0,
                    List.of()
            );
        }

        double totalBudget = activePlan.computeTotal();
        int openRequests = (int) allPlans.stream()
            .filter(p -> p.getStatus() == BudgetStatus.PENDING)
            .count();

        // Build category progress list
        List<BudgetCategoryProgress> progresses = new ArrayList<>();
        for (BudgetPosition position : activePlan.getPositions()) {
            double plannedAmount = position.getTargetAmount();
            double actualAmount = 0.0; // Would need TransactionService to calculate this

            progresses.add(new BudgetCategoryProgress(
                    position.getCategory(),
                    plannedAmount,
                    actualAmount
            ));
        }

        return new BudgetDashboardSnapshot(
                activePlan.getTitle(),
                activePlan.getStartDate().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")),
                totalBudget,
                0.0, // Total spent would be calculated from transactions
                totalBudget, // Available = Total - Spent
                openRequests,
                progresses
        );
    }
}
