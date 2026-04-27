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
 */
public class BudgetPlanService {

    private static final Logger LOG = Logger.getLogger(BudgetPlanService.class.getName());

    private final BudgetPlanRepository budgetPlanRepository;
    private final TransactionService transactionService;

    public BudgetPlanService(BudgetPlanRepository budgetPlanRepository, TransactionService transactionService) {
        this.budgetPlanRepository = budgetPlanRepository;
        this.transactionService = transactionService;
    }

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

    public Optional<BudgetPlan> findById(String id) {
        return loadAll().stream().filter(p -> p.getId().equals(id)).findFirst();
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

    public BudgetPlanSubmission getActivePlan() {
        Optional<BudgetPlan> activePlan = getCurrentlyActivePlan();
        
        if (activePlan.isPresent()) {
            BudgetPlan plan = activePlan.get();
            Map<String, Double> allocations = new HashMap<>();
            for (BudgetPosition pos : plan.getPositions()) {
                allocations.put(pos.getCategory(), pos.getTargetAmount());
            }
            return new BudgetPlanSubmission(
                    plan.getTitle(), plan.getStartDate(), plan.getEndDate(),
                    "", java.time.LocalDateTime.now(), allocations
            );
        }

        LocalDate startDate = LocalDate.now().withDayOfMonth(1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        return new BudgetPlanSubmission(
                "Budgetplan " + YearMonth.from(startDate),
                startDate, endDate, "", java.time.LocalDateTime.now(), new HashMap<>()
        );
    }

    private Optional<BudgetPlan> getCurrentlyActivePlan() {
        List<BudgetPlan> allPlans = loadAll();
        LocalDate now = LocalDate.now();
        
        Optional<BudgetPlan> approved = allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .filter(p -> (p.getStartDate().isBefore(now) || p.getStartDate().isEqual(now)) 
                          && (p.getEndDate().isAfter(now) || p.getEndDate().isEqual(now)))
                .findFirst();
        
        if (approved.isPresent()) return approved;

        return allPlans.stream()
                .filter(p -> p.getStatus() == BudgetStatus.PENDING)
                .findFirst();
    }

    public void submitBudgetPlan(BudgetPlanSubmission submission) {
        BudgetPlan plan = new BudgetPlan(
                submission.planName(), "Budgetplan",
                submission.startDate(), submission.endDate()
        );
        for (Map.Entry<String, Double> entry : submission.allocations().entrySet()) {
            plan.getPositions().add(new BudgetPosition(entry.getKey(), entry.getValue()));
        }
        submit(plan, "System");
    }

    public BudgetDashboardSnapshot buildDashboardSnapshot() {
        return getCurrentlyActivePlan()
                .map(p -> buildDashboardSnapshot(p.getId()))
                .orElse(new BudgetDashboardSnapshot(
                        "Kein Budgetplan aktiv", "", 0.0, 0.0, 0.0,
                        (int) loadAll().stream().filter(pl -> pl.getStatus() == BudgetStatus.PENDING).count(),
                        List.of()
                ));
    }

    public BudgetDashboardSnapshot buildDashboardSnapshot(String planId) {
        Optional<BudgetPlan> planOpt = findById(planId);

        if (planOpt.isEmpty()) {
            return new BudgetDashboardSnapshot(
                    "Projekt nicht gefunden", "", 0.0, 0.0, 0.0, 0, List.of()
            );
        }

        BudgetPlan plan = planOpt.get();
        double totalBudget = plan.computeTotal();
        
        List<Transaction> allTransactions = transactionService.loadAll();
        Map<String, Double> spendingByCategory = new HashMap<>();
        
        for (Transaction t : allTransactions) {
            if (t.getType() == TransactionType.EXPENSE && plan.getId().equals(t.getPlanId())) {
                spendingByCategory.merge(t.getCategory(), t.getAmount(), Double::sum);
            }
        }

        double totalSpent = spendingByCategory.values().stream().mapToDouble(Double::doubleValue).sum();

        List<BudgetCategoryProgress> progresses = new ArrayList<>();
        for (BudgetPosition position : plan.getPositions()) {
            double plannedAmount = position.getTargetAmount();
            double actualAmount = spendingByCategory.getOrDefault(position.getCategory(), 0.0);
            progresses.add(new BudgetCategoryProgress(position.getCategory(), plannedAmount, actualAmount));
        }

        return new BudgetDashboardSnapshot(
                plan.getTitle(),
                plan.getStartDate().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")),
                totalBudget, totalSpent, totalBudget - totalSpent,
                (int) loadAll().stream().filter(p -> p.getStatus() == BudgetStatus.PENDING).count(),
                progresses
        );
    }

    public int getApprovedThisMonthCount() {
        YearMonth now = YearMonth.now();
        return (int) loadAll().stream()
                .filter(p -> p.getStatus() == BudgetStatus.APPROVED)
                .filter(p -> YearMonth.from(p.getStartDate()).equals(now))
                .count();
    }

    /**
     * Checks if adding an expense will exceed the budget for a category in a specific plan.
     */
    public Optional<String> checkBudgetThreshold(String planId, String category, double newAmount) {
        Optional<BudgetPlan> planOpt = findById(planId);
        if (planOpt.isEmpty()) return Optional.empty();
        
        BudgetPlan plan = planOpt.get();
        Optional<BudgetPosition> positionOpt = plan.getPositions().stream()
                .filter(p -> p.getCategory().equalsIgnoreCase(category))
                .findFirst();
        
        if (positionOpt.isEmpty()) return Optional.empty();
        
        double planned = positionOpt.get().getTargetAmount();
        
        double currentSpent = transactionService.loadAll().stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE && plan.getId().equals(t.getPlanId()))
                .filter(t -> t.getCategory().equalsIgnoreCase(category))
                .mapToDouble(Transaction::getAmount)
                .sum();
        
        double totalWithNew = currentSpent + newAmount;
        
        if (totalWithNew > planned) {
            return Optional.of(String.format(
                "Achtung: Das Budget für die Kategorie '%s' im Projekt '%s' wird überschritten! " +
                "(Geplant: CHF %.2f, Aktuell: CHF %.2f, Neu: CHF %.2f)",
                category, plan.getTitle(), planned, currentSpent, totalWithNew));
        } else if (totalWithNew == planned) {
            return Optional.of(String.format(
                "Info: Mit dieser Ausgabe ist das Budget für '%s' im Projekt '%s' genau erreicht.", 
                category, plan.getTitle()));
        }
        
        return Optional.empty();
    }
}
