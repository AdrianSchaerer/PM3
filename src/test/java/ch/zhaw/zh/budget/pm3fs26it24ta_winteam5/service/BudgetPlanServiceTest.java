package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BudgetPlanServiceTest {

    private StubBudgetPlanRepository repo;
    private TransactionService transactionService;
    private BudgetPlanService service;
    private static final LocalDate TODAY = LocalDate.now();
    private static final LocalDate NEXT_MONTH = TODAY.plusMonths(1);

    @BeforeEach
    void setUp() {
        repo = new StubBudgetPlanRepository();
        transactionService = new TransactionService(new StubTransactionRepository());
        service = new BudgetPlanService(repo, transactionService);
    }

    @Test
    void submit_validPlan_setsPendingAndSaves() {
        BudgetPlan plan = planWithPositions("Sommerfest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", 500.0));

        service.submit(plan, "Kassierer");

        assertEquals(BudgetStatus.PENDING, plan.getStatus());
        assertEquals("Kassierer", plan.getCreatedBy());
        assertEquals(1, repo.savedPlans.size());
    }

    @Test
    void submit_emptyTitle_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", 500.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_nullStartDate_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", null, NEXT_MONTH,
                new BudgetPosition("Events", 500.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_nullEndDate_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, null,
                new BudgetPosition("Events", 500.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_endBeforeStart_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", NEXT_MONTH, TODAY,
                new BudgetPosition("Events", 500.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_noPositions_throwsIllegalArgumentException() {
        BudgetPlan plan = new BudgetPlan("Fest", "", TODAY, NEXT_MONTH);
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_zeroAmount_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", 0.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_negativeAmount_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", -100.0));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_multiplePositions_computesTotalCorrectly() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", 500.0),
                new BudgetPosition("Material", 200.0),
                new BudgetPosition("Marketing", 300.0));

        service.submit(plan, "Kassierer");

        assertEquals(1000.0, plan.computeTotal(), 0.001);
    }

    // --- Helper methods ---

    private BudgetPlan planWithPositions(String title, LocalDate start, LocalDate end, BudgetPosition... positions) {
        BudgetPlan plan = new BudgetPlan(title, "", start, end);
        plan.setPositions(new ArrayList<>(List.of(positions)));
        return plan;
    }

    // --- Stub repository ---

    static class StubBudgetPlanRepository extends BudgetPlanRepository {
        final List<BudgetPlan> savedPlans = new ArrayList<>();

        StubBudgetPlanRepository() {
            super(true);
        }

        @Override
        public void save(BudgetPlan entity) {
            savedPlans.add(entity);
        }

        @Override
        public List<BudgetPlan> findAll() {
            return savedPlans;
        }
    }

    static class StubTransactionRepository extends TransactionRepository {
        final List<Transaction> transactions = new ArrayList<>();

        @Override
        public List<Transaction> findAll() {
            return transactions;
        }
    }
}
