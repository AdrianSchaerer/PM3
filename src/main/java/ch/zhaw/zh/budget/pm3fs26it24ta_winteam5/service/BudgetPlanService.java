package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;

/**
 * In-memory service for finance overview and budget submissions.
 *
 * <p>The service derives the actual spending from the existing transaction
 * repository and keeps the latest submitted budget plan in memory so the UI can
 * render KPI cards and category progress bars.</p>
 */
public class BudgetPlanService {

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("MM/yyyy");

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Events",
            "Material",
            "Marketing",
            "Verpflegung",
            "Sonstiges"
    );

    private final TransactionService transactionService;

    private BudgetPlanSubmission activePlan;
    private int openRequests;

    /**
     * Creates a new finance service.
     *
     * @param transactionService service used to read persisted transactions
     */
    public BudgetPlanService(TransactionService transactionService) {
        this.transactionService = transactionService;
        this.activePlan = createDefaultPlan();
        this.openRequests = 0;
    }

    /**
     * Returns the categories used by the UI form.
     *
     * @return stable list of categories
     */
    public List<String> getDefaultCategories() {
        return DEFAULT_CATEGORIES;
    }

    /**
     * Returns the currently active budget plan.
     *
     * @return latest plan or the built-in default plan
     */
    public synchronized BudgetPlanSubmission getActivePlan() {
        return activePlan;
    }

    /**
     * Returns the number of currently open budget submissions.
     *
     * @return open request count
     */
    public synchronized int getOpenRequests() {
        return openRequests;
    }

    /**
     * Builds the dashboard snapshot used by the finance overview.
     *
     * @return immutable snapshot with KPI data and category rows
     */
    public synchronized BudgetDashboardSnapshot buildDashboardSnapshot() {
        Map<String, Double> plannedAllocations = normalizeAllocations(activePlan.allocations());
        Map<String, Double> actualByCategory = aggregateActualExpenses();

        List<String> categories = new ArrayList<>(plannedAllocations.keySet());
        actualByCategory.keySet().stream()
                .filter(category -> !containsCategory(categories, category))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(categories::add);

        List<BudgetCategoryProgress> progressRows = categories.stream()
                .map(category -> new BudgetCategoryProgress(
                        category,
                        plannedAllocations.getOrDefault(category, 0.0),
                        actualByCategory.getOrDefault(category, 0.0)))
                .toList();

        double totalBudget = progressRows.stream().mapToDouble(BudgetCategoryProgress::plannedAmount).sum();
        double totalSpent = progressRows.stream().mapToDouble(BudgetCategoryProgress::actualAmount).sum();
        double availableBudget = totalBudget - totalSpent;

        return new BudgetDashboardSnapshot(
                activePlan.planName(),
                activePlan.period(),
                totalBudget,
                totalSpent,
                availableBudget,
                openRequests,
                progressRows);
    }

    /**
     * Stores a new budget submission and marks it as an open request.
     *
     * @param submission form data from the dialog
     */
    public synchronized void submitBudgetPlan(BudgetPlanSubmission submission) {
        Objects.requireNonNull(submission, "submission");

        if (submission.planName() == null || submission.planName().isBlank()) {
            throw new IllegalArgumentException("Bitte einen Budgetnamen eingeben.");
        }
        if (submission.period() == null || submission.period().isBlank()) {
            throw new IllegalArgumentException("Bitte einen Zeitraum angeben.");
        }
        if (submission.allocations() == null || submission.allocations().isEmpty()) {
            throw new IllegalArgumentException("Bitte mindestens eine Kategorie mit Budget befüllen.");
        }

        Map<String, Double> normalized = normalizeAllocations(submission.allocations());
        double total = normalized.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0.0) {
            throw new IllegalArgumentException("Das Gesamtbudget muss grösser als 0 sein.");
        }

        for (Map.Entry<String, Double> entry : normalized.entrySet()) {
            if (entry.getValue() < 0.0) {
                throw new IllegalArgumentException("Budgets pro Kategorie dürfen nicht negativ sein.");
            }
        }

        this.activePlan = new BudgetPlanSubmission(
                submission.planName().trim(),
                submission.period().trim(),
                submission.note() == null ? "" : submission.note().trim(),
                submission.submittedAt() == null ? LocalDateTime.now() : submission.submittedAt(),
                normalized);
        this.openRequests = 1;
    }

    private BudgetPlanSubmission createDefaultPlan() {
        Map<String, Double> allocations = new LinkedHashMap<>();
        allocations.put("Events", 1200.0);
        allocations.put("Material", 600.0);
        allocations.put("Marketing", 400.0);
        allocations.put("Verpflegung", 300.0);
        allocations.put("Sonstiges", 200.0);
        return new BudgetPlanSubmission(
                "Standard-Budgetplan",
                LocalDateTime.now().format(PERIOD_FORMAT),
                "",
                LocalDateTime.now(),
                allocations);
    }

    private Map<String, Double> aggregateActualExpenses() {
        return transactionService.loadAllExpenses().stream()
                .filter(Objects::nonNull)
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .filter(transaction -> !normalizeCategoryName(transaction.getCategory()).isBlank())
                .collect(Collectors.toMap(
                        transaction -> normalizeCategoryName(transaction.getCategory()),
                        Transaction::getAmount,
                        Double::sum,
                        LinkedHashMap::new));
    }

    private Map<String, Double> normalizeAllocations(Map<String, Double> allocations) {
        Map<String, Double> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : allocations.entrySet()) {
            String category = normalizeCategoryName(entry.getKey());
            if (category.isBlank()) {
                continue;
            }
            normalized.put(category, entry.getValue() == null ? 0.0 : entry.getValue());
        }

        if (normalized.isEmpty()) {
            for (String category : DEFAULT_CATEGORIES) {
                normalized.put(category, 0.0);
            }
        }

        return normalized;
    }

    private String normalizeCategoryName(String category) {
        if (category == null) {
            return "";
        }
        String trimmed = category.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        if (containsCategory(DEFAULT_CATEGORIES, trimmed)) {
            return DEFAULT_CATEGORIES.stream()
                    .filter(defaultCategory -> defaultCategory.equalsIgnoreCase(trimmed))
                    .findFirst()
                    .orElse(trimmed);
        }
        return trimmed;
    }

    private boolean containsCategory(List<String> categories, String candidate) {
        return categories.stream().anyMatch(existing -> existing.equalsIgnoreCase(candidate));
    }
}


