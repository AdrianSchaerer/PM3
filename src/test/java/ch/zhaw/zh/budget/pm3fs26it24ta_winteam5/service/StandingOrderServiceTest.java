package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.IntervalType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.StandingOrderRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

class StandingOrderServiceTest {

    private StubStandingOrderRepository repo;
    private StubTransactionRepository txRepo;
    private StandingOrderService service;

    private static final LocalDate TODAY   = LocalDate.now();
    private static final String    PLAN_ID = "plan-001";

    @BeforeEach
    void setUp() {
        repo    = new StubStandingOrderRepository();
        txRepo  = new StubTransactionRepository();
        service = new StandingOrderService(repo, txRepo);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private StandingOrder monthlyExpense(String description, LocalDate startDate) {
        return new StandingOrder(description, BigDecimal.valueOf(250.0), "Sonstiges",
                IntervalType.MONTHLY, startDate, "kassierer", TransactionType.EXPENSE, PLAN_ID);
    }

    private StandingOrder weeklyIncome(String description, LocalDate startDate) {
        return new StandingOrder(description, BigDecimal.valueOf(100.0), "Material",
                IntervalType.WEEKLY, startDate, "kassierer", TransactionType.INCOME, PLAN_ID);
    }

    private StandingOrder yearlyExpense(String description, LocalDate startDate) {
        return new StandingOrder(description, BigDecimal.valueOf(1200.0), "Versicherung",
                IntervalType.YEARLY, startDate, "kassierer", TransactionType.EXPENSE, PLAN_ID);
    }

    // -------------------------------------------------------------------------
    // validateOrder
    // -------------------------------------------------------------------------

    @Test
    void validateOrder_valid_doesNotThrow() {
        assertDoesNotThrow(() -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_blankDescription_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "  ", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_nullDescription_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                null, BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_zeroAmount_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.ZERO, "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_negativeAmount_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(-100.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_blankCategory_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_nullCategory_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), null, IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_nullIntervalType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", null, TODAY,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_nullStartDate_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, null,
                TransactionType.EXPENSE, PLAN_ID));
    }

    @Test
    void validateOrder_nullType_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY, null, PLAN_ID));
    }

    @Test
    void validateOrder_blankBudgetPlanId_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, "  "));
    }

    @Test
    void validateOrder_nullBudgetPlanId_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateOrder(
                "Miete", BigDecimal.valueOf(500.0), "Sonstiges", IntervalType.MONTHLY, TODAY,
                TransactionType.EXPENSE, null));
    }

    // -------------------------------------------------------------------------
    // save
    // -------------------------------------------------------------------------

    @Test
    void save_validOrder_persistsToRepository() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        service.save(order);
        assertEquals(1, repo.savedOrders.size());
        assertSame(order, repo.savedOrders.get(0));
    }

    @Test
    void save_nullOrder_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.save(null));
        assertEquals(0, repo.savedOrders.size());
    }

    @Test
    void save_budgetPlanIdIsPersistedOnOrder() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        service.save(order);
        assertEquals(PLAN_ID, repo.savedOrders.get(0).getBudgetPlanId());
    }

    // -------------------------------------------------------------------------
    // loadAll / findById / delete / update
    // -------------------------------------------------------------------------

    @Test
    void loadAll_empty_returnsEmptyList() {
        assertTrue(service.loadAll().isEmpty());
    }

    @Test
    void loadAll_returnsAllOrders() {
        StandingOrder a = monthlyExpense("Miete", TODAY);
        StandingOrder b = monthlyExpense("Strom", TODAY);
        repo.savedOrders.add(a);
        repo.savedOrders.add(b);
        List<StandingOrder> result = service.loadAll();
        assertEquals(2, result.size());
        assertTrue(result.contains(a));
        assertTrue(result.contains(b));
    }

    @Test
    void findById_existingId_returnsOrder() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        repo.savedOrders.add(order);
        assertSame(order, service.findById(order.getId()));
    }

    @Test
    void findById_nonExistingId_returnsNull() {
        assertNull(service.findById("non-existing-id"));
    }

    @Test
    void delete_callsRepositoryDelete() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        repo.savedOrders.add(order);
        service.delete(order);
        assertEquals(1, repo.deletedOrders.size());
        assertSame(order, repo.deletedOrders.get(0));
    }

    @Test
    void update_callsRepositoryUpdate() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        repo.savedOrders.add(order);
        service.update(order);
        assertEquals(1, repo.updatedOrders.size());
        assertSame(order, repo.updatedOrders.get(0));
    }

    // -------------------------------------------------------------------------
    // generateDueTransactions — when first execution
    // -------------------------------------------------------------------------

    @Test
    void generateDueTransactions_neverExecuted_startDateInPast_generatesOneTransaction() {
        // yesterday as startDate: 1 execution, then next = yesterday + 1 month > today
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(1, result.size());
    }

    @Test
    void generateDueTransactions_neverExecuted_startDateIsToday_generatesOneTransaction() {
        StandingOrder order = monthlyExpense("Miete", TODAY);
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(1, result.size());
    }

    @Test
    void generateDueTransactions_neverExecuted_startDateInFuture_generatesNone() {
        StandingOrder order = monthlyExpense("Miete", TODAY.plusDays(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(0, result.size());
    }

    // -------------------------------------------------------------------------
    // generateDueTransactions — after prior executions
    // -------------------------------------------------------------------------

    @Test
    void generateDueTransactions_lastExecutedLastMonth_generatesOne() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusMonths(2));
        order.setLastExecuted(TODAY.minusMonths(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(1, result.size());
    }

    @Test
    void generateDueTransactions_lastExecutedToday_generatesNone() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusMonths(1));
        order.setLastExecuted(TODAY);
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(0, result.size());
    }

    @Test
    void generateDueTransactions_threeMonthsOverdue_generatesThreeTransactions() {
        // lastExecuted = 3 months ago → runs for months -2, -1, 0 (today) = 3 executions
        StandingOrder order = monthlyExpense("Miete", TODAY.minusMonths(4));
        order.setLastExecuted(TODAY.minusMonths(3));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(3, result.size());
    }

    @Test
    void generateDueTransactions_weekly_generatesCorrectCount() {
        StandingOrder order = weeklyIncome("Hilfslohn", TODAY.minusWeeks(4));
        order.setLastExecuted(TODAY.minusWeeks(3));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(3, result.size());
    }

    @Test
    void generateDueTransactions_yearly_generatesOne() {
        StandingOrder order = yearlyExpense("Versicherung", TODAY.minusYears(2));
        order.setLastExecuted(TODAY.minusYears(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(1, result.size());
    }

    // -------------------------------------------------------------------------
    // generateDueTransactions — side effects
    // -------------------------------------------------------------------------

    @Test
    void generateDueTransactions_updatesLastExecutedOnOrder() {
        LocalDate startDate = TODAY.minusDays(1);
        StandingOrder order = monthlyExpense("Miete", startDate);
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(startDate, order.getLastExecuted());
    }

    @Test
    void generateDueTransactions_callsRepositoryUpdateForEachExecution() {
        // lastExecuted = 2 months ago → next = 1 month ago, then today → 2 executions
        StandingOrder order = monthlyExpense("Miete", TODAY.minusMonths(3));
        order.setLastExecuted(TODAY.minusMonths(2));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(2, repo.updatedOrders.size());
    }

    @Test
    void generateDueTransactions_savesTransactionsToTransactionRepository() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(1, txRepo.transactions.size());
    }

    @Test
    void generateDueTransactions_transactionAmountMatchesOrder() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(0, BigDecimal.valueOf(250.0).compareTo(txRepo.transactions.get(0).getAmount()));
    }

    @Test
    void generateDueTransactions_transactionCategoryMatchesOrder() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals("Sonstiges", txRepo.transactions.get(0).getCategory());
    }

    @Test
    void generateDueTransactions_transactionTypeMatchesOrder() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(TransactionType.EXPENSE, txRepo.transactions.get(0).getType());
    }

    @Test
    void generateDueTransactions_incomeOrder_transactionTypeIsIncome() {
        StandingOrder order = weeklyIncome("Mitgliederbeitrag", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(TransactionType.INCOME, txRepo.transactions.get(0).getType());
    }

    @Test
    void generateDueTransactions_transactionDescriptionContainsOrderDescription() {
        StandingOrder order = monthlyExpense("Vereinslokal Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertTrue(txRepo.transactions.get(0).getDescription().contains("Vereinslokal Miete"));
    }

    @Test
    void generateDueTransactions_transactionDateMatchesExecutionDate() {
        LocalDate startDate = TODAY.minusDays(1);
        StandingOrder order = monthlyExpense("Miete", startDate);
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(startDate, txRepo.transactions.get(0).getDate());
    }

    @Test
    void generateDueTransactions_transactionInheritesBudgetPlanId() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        service.generateDueTransactions(order, TODAY, "kassierer");

        assertEquals(PLAN_ID, txRepo.transactions.get(0).getBudgetPlanId());
    }

    // -------------------------------------------------------------------------
    // processAllDueOrders
    // -------------------------------------------------------------------------

    @Test
    void processAllDueOrders_noActiveOrders_returnsEmptyList() {
        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");
        assertTrue(result.isEmpty());
    }

    @Test
    void processAllDueOrders_inactiveOrder_isSkipped() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        order.setActive(false);
        repo.savedOrders.add(order);

        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");

        assertTrue(result.isEmpty());
        assertEquals(0, txRepo.transactions.size());
    }

    @Test
    void processAllDueOrders_dueMonthlyOrder_generatesTransaction() {
        StandingOrder order = monthlyExpense("Miete", TODAY.minusDays(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");

        assertEquals(1, result.size());
        assertEquals(1, txRepo.transactions.size());
    }

    @Test
    void processAllDueOrders_notYetDueOrder_generatesNoTransactions() {
        StandingOrder order = monthlyExpense("Miete", TODAY.plusMonths(1));
        repo.savedOrders.add(order);

        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");

        assertTrue(result.isEmpty());
    }

    @Test
    void processAllDueOrders_multipleActiveOrders_generatesTransactionsForEach() {
        repo.savedOrders.add(monthlyExpense("Miete",       TODAY.minusDays(1)));
        repo.savedOrders.add(monthlyExpense("Versicherung", TODAY.minusDays(1)));

        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");

        assertEquals(2, result.size());
        assertEquals(2, txRepo.transactions.size());
    }

    @Test
    void processAllDueOrders_mixOfActiveAndInactive_onlyProcessesActive() {
        StandingOrder active   = monthlyExpense("Miete", TODAY.minusDays(1));
        StandingOrder inactive = monthlyExpense("Strom", TODAY.minusDays(1));
        inactive.setActive(false);
        repo.savedOrders.add(active);
        repo.savedOrders.add(inactive);

        List<Transaction> result = service.processAllDueOrders(TODAY, "kassierer");

        assertEquals(1, result.size());
    }

    @Test
    void processAllDueOrders_generatedTransactionsCarryBudgetPlanId() {
        repo.savedOrders.add(monthlyExpense("Miete", TODAY.minusDays(1)));

        service.processAllDueOrders(TODAY, "kassierer");

        assertEquals(PLAN_ID, txRepo.transactions.get(0).getBudgetPlanId());
    }

    // -------------------------------------------------------------------------
    // Stub repositories
    // -------------------------------------------------------------------------

    static class StubStandingOrderRepository extends StandingOrderRepository {
        final List<StandingOrder> savedOrders   = new ArrayList<>();
        final List<StandingOrder> updatedOrders = new ArrayList<>();
        final List<StandingOrder> deletedOrders = new ArrayList<>();

        StubStandingOrderRepository() { super(true); }

        @Override public void save(StandingOrder entity) { savedOrders.add(entity); }

        @Override
        public void update(StandingOrder entity) {
            updatedOrders.add(entity);
        }

        @Override
        public void delete(StandingOrder entity) {
            deletedOrders.add(entity);
            savedOrders.removeIf(o -> o.getId().equals(entity.getId()));
        }

        @Override
        public StandingOrder findById(String id) {
            return savedOrders.stream()
                    .filter(o -> o.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }

        @Override public List<StandingOrder> findAll() { return savedOrders; }

        @Override
        public List<StandingOrder> findAllActive() {
            return savedOrders.stream().filter(StandingOrder::isActive).toList();
        }
    }

    static class StubTransactionRepository extends TransactionRepository {
        final List<Transaction> transactions = new ArrayList<>();

        StubTransactionRepository() { super(true); }

        @Override public void save(Transaction entity) { transactions.add(entity); }

        @Override public List<Transaction> findAll() { return transactions; }

        @Override
        public Transaction findById(String id) {
            return transactions.stream()
                    .filter(t -> t.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }
    }
}
