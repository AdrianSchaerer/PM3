package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;

import java.util.List;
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
}
