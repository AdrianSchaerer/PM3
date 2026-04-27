package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Business logic for budget plan submission (UC-05) and budget monitoring.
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
    private final TransactionService transactionService;

    public BudgetPlanService(BudgetPlanRepository budgetPlanRepository, TransactionService transactionService) {
        this.budgetPlanRepository = budgetPlanRepository;
        this.transactionService = transactionService;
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
        // Find approved plan for current date, or the latest pending plan
        Optional<BudgetPlan> activePlan = getCurrentlyActivePlan();
        
        if (activePlan.isPresent()) {
            BudgetPlan plan = activePlan.get();
            Map<String, Double> allocations = new HashMap<>();
            for (BudgetPosition pos : plan.getPositions()) {
                allocations.put(pos.getCategory(), pos.getTargetAmount());
            }
            return new BudgetPlanSubmission(
                    plan.getTitle(),
                    plan.getStartDate(),
                    plan.getEndDate(),
                    "",
                    java.time.LocalDateTime.now(),
                    allocations
            );
        }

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

    private Optional<BudgetPlan> getCurrentlyActivePlan() {
        List<BudgetPlan> allPlans = loadAll();
        LocalDate now = LocalDate.now();
        
        // First priority: Approved plan covering today
        Optional<BudgetPlan> approved = allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .filter(p -> (p.getStartDate().isBefore(now) || p.getStartDate().isEqual(now)) 
                          && (p.getEndDate().isAfter(now) || p.getEndDate().isEqual(now)))
                .findFirst();
        
        if (approved.isPresent()) return approved;

        // Second priority: Most recent pending plan
        return allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.PENDING)
                .findFirst();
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
        Optional<BudgetPlan> activePlanOpt = getCurrentlyActivePlan();

        if (activePlanOpt.isEmpty()) {
            return new BudgetDashboardSnapshot(
                    "Kein Budgetplan aktiv",
                    "",
                    0.0,
                    0.0,
                    0.0,
                    (int) loadAll().stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count(),
                    List.of()
            );
        }

        BudgetPlan activePlan = activePlanOpt.get();
        double totalBudget = activePlan.computeTotal();
        
        // Calculate actual spending from transactions within the plan's period
        List<Transaction> allTransactions = transactionService.loadAll();
        Map<String, Double> spendingByCategory = new HashMap<>();
        
        for (Transaction t : allTransactions) {
            if (t.getType() == TransactionType.EXPENSE && isWithinPlan(t, activePlan)) {
                spendingByCategory.merge(t.getCategory(), t.getAmount(), Double::sum);
            }
        }

        double totalSpent = spendingByCategory.values().stream().mapToDouble(Double::doubleValue).sum();

        // Build category progress list
        List<BudgetCategoryProgress> progresses = new ArrayList<>();
        for (BudgetPosition position : activePlan.getPositions()) {
            double plannedAmount = position.getTargetAmount();
            double actualAmount = spendingByCategory.getOrDefault(position.getCategory(), 0.0);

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
                totalSpent,
                totalBudget - totalSpent,
                (int) loadAll().stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count(),
                progresses
        );
    }

    private boolean isWithinPlan(Transaction t, BudgetPlan plan) {
        LocalDate d = t.getDate();
        return (d.isAfter(plan.getStartDate()) || d.isEqual(plan.getStartDate()))
                && (d.isBefore(plan.getEndDate()) || d.isEqual(plan.getEndDate()));
    }

    /**
     * Gets the count of approved budget plans for the current month.
     *
     * @return count of approved plans
     */
    public int getApprovedThisMonthCount() {
        YearMonth now = YearMonth.now();
        return (int) loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .filter(p -> YearMonth.from(p.getStartDate()).equals(now))
                .count();
    }

    /**
     * Checks if adding an expense will exceed the budget for a category.
     *
     * @param category the category to check
     * @param newAmount the additional amount to add
     * @return an Optional message if the budget is reached or exceeded, empty otherwise
     */
    public Optional<String> checkBudgetThreshold(String category, double newAmount) {
        Optional<BudgetPlan> activePlanOpt = getCurrentlyActivePlan();
        if (activePlanOpt.isEmpty()) return Optional.empty();
        
        BudgetPlan plan = activePlanOpt.get();
        Optional<BudgetPosition> positionOpt = plan.getPositions().stream()
                .filter(p -> p.getCategory().equalsIgnoreCase(category))
                .findFirst();
        
        if (positionOpt.isEmpty()) return Optional.empty();
        
        double planned = positionOpt.get().getTargetAmount();
        
        // Calculate current spending for this category in this plan
        double currentSpent = transactionService.loadAll().stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE && isWithinPlan(t, plan))
                .filter(t -> t.getCategory().equalsIgnoreCase(category))
                .mapToDouble(Transaction::getAmount)
                .sum();
        
        double totalWithNew = currentSpent + newAmount;
        
        if (totalWithNew > planned) {
            return Optional.of(String.format(
                "Achtung: Das Budget für die Kategorie '%s' wird überschritten! " +
                "(Geplant: CHF %.2f, Aktuell: CHF %.2f, Neu: CHF %.2f)",
                category, planned, currentSpent, totalWithNew));
        } else if (totalWithNew == planned) {
            return Optional.of(String.format(
                "Info: Mit dieser Ausgabe ist das Budget für die Kategorie '%s' genau erreicht. " +
                "(CHF %.2f)", category, planned));
        }
        
        return Optional.empty();
    }
}
