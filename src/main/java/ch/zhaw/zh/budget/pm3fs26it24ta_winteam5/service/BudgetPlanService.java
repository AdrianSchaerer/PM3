package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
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

    /**
     * Approves a pending budget plan.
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
        budgetPlanRepository.update(plan);
        LOG.info("Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " genehmigt.");
    }

    /**
     * Rejects a pending budget plan with a mandatory comment.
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
        plan.setReviewComment(comment.trim());
        budgetPlanRepository.update(plan);
        LOG.info("Budgetplan '" + plan.getTitle() + "' von " + reviewerUsername + " abgelehnt.");
    }

    public List<BudgetPlan> loadAll() {
        return budgetPlanRepository.findAll();
    }

    public BudgetPlan loadById(String id) {
        return budgetPlanRepository.findById(id);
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
