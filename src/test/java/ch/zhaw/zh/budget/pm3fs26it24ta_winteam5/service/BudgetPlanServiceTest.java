package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetDashboardSnapshot;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlanSubmission;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.BudgetPlanRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
        service = new BudgetPlanService(repo);
    }

    @Test
    void submit_validPlan_setsPendingAndSaves() {
        BudgetPlan plan = planWithPositions("Sommerfest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        service.submit(plan, "Kassierer");

        assertEquals(BudgetStatus.PENDING, plan.getStatus());
        assertEquals("Kassierer", plan.getCreatedBy());
        assertEquals(1, repo.savedPlans.size());
    }

    @Test
    void submit_emptyTitle_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_nullStartDate_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", null, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_nullEndDate_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, null,
                new BudgetPosition("Events", bd(500.0)));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_endBeforeStart_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", NEXT_MONTH, TODAY,
                new BudgetPosition("Events", bd(500.0)));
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
                new BudgetPosition("Events", bd(0.0)));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_negativeAmount_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(-100.0)));
        assertThrows(IllegalArgumentException.class, () -> service.submit(plan, "Kassierer"));
    }

    @Test
    void submit_multiplePositions_computesTotalCorrectly() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)),
                new BudgetPosition("Material", bd(200.0)),
                new BudgetPosition("Marketing", bd(300.0)));

        service.submit(plan, "Kassierer");

        assertEquals(0, BigDecimal.valueOf(1000.0).compareTo(plan.computeTotal()));
    }

    @Test
    void approve_president_setsApprovedAndUpdates() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        service.approve(plan, UserRole.PRAESIDENT, "Praesident");

        assertEquals(BudgetStatus.APPROVED, plan.getStatus());
        assertEquals(1, repo.updatedPlans.size());
        assertSame(plan, repo.updatedPlans.get(0));
    }

    @Test
    void approve_admin_setsApprovedAndUpdates() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        service.approve(plan, UserRole.ADMIN, "Admin");

        assertEquals(BudgetStatus.APPROVED, plan.getStatus());
        assertEquals(1, repo.updatedPlans.size());
    }

    @Test
    void approve_kassierer_throwsSecurityException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        assertThrows(SecurityException.class,
                () -> service.approve(plan, UserRole.KASSIERER, "Kassierer"));

        assertEquals(0, repo.updatedPlans.size());
    }

    @Test
    void approve_nonPendingPlan_throwsIllegalStateException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));
        plan.setStatus(BudgetStatus.APPROVED);

        assertThrows(IllegalStateException.class,
                () -> service.approve(plan, UserRole.PRAESIDENT, "Praesident"));

        assertEquals(0, repo.updatedPlans.size());
    }

    @Test
    void reject_president_setsRejectedStoresTrimmedCommentAndUpdates() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        service.reject(plan, UserRole.PRAESIDENT, "Praesident", "  Zu teuer  ");

        assertEquals(BudgetStatus.REJECTED, plan.getStatus());
        assertEquals("Zu teuer", plan.getReviewComment());
        assertEquals(1, repo.updatedPlans.size());
    }

    @Test
    void reject_admin_setsRejectedAndUpdates() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        service.reject(plan, UserRole.ADMIN, "Admin", "Nicht plausibel");

        assertEquals(BudgetStatus.REJECTED, plan.getStatus());
        assertEquals("Nicht plausibel", plan.getReviewComment());
        assertEquals(1, repo.updatedPlans.size());
    }

    @Test
    void reject_kassierer_throwsSecurityException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        assertThrows(SecurityException.class,
                () -> service.reject(plan, UserRole.KASSIERER, "Kassierer", "Nein"));

        assertEquals(0, repo.updatedPlans.size());
    }

    @Test
    void reject_blankComment_throwsIllegalArgumentException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));

        assertThrows(IllegalArgumentException.class,
                () -> service.reject(plan, UserRole.PRAESIDENT, "Praesident", "   "));

        assertEquals(0, repo.updatedPlans.size());
    }

    @Test
    void reject_nonPendingPlan_throwsIllegalStateException() {
        BudgetPlan plan = planWithPositions("Fest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)));
        plan.setStatus(BudgetStatus.APPROVED);

        assertThrows(IllegalStateException.class,
                () -> service.reject(plan, UserRole.PRAESIDENT, "Praesident", "Zu spät"));

        assertEquals(0, repo.updatedPlans.size());
    }

    @Test
    void getActivePlan_returnsCurrentMonthDefaults() {
        BudgetPlanSubmission submission = service.getActivePlan();

        YearMonth currentMonth = YearMonth.now();

        assertEquals("Budgetplan " + currentMonth, submission.planName());
        assertEquals(LocalDate.now().withDayOfMonth(1), submission.startDate());
        assertEquals(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()), submission.endDate());
        assertTrue(submission.allocations().isEmpty());
        assertNotNull(submission.submittedAt());
    }

    @Test
    void submitBudgetPlan_validSubmission_createsPendingPlanWithPositions() {
        BudgetPlanSubmission submission = new BudgetPlanSubmission(
                "Budget Frühling",
                TODAY,
                NEXT_MONTH,
                "Notiz",
                java.time.LocalDateTime.now(),
                Map.of(
                    "Events", bd(500.0),
                    "Material", bd(200.0)
                )
        );

        service.submitBudgetPlan(submission);

        assertEquals(1, repo.savedPlans.size());

        BudgetPlan saved = repo.savedPlans.get(0);
        assertEquals("Budget Frühling", saved.getTitle());
        assertEquals("Budgetplan", saved.getEvent());
        assertEquals(BudgetStatus.PENDING, saved.getStatus());
        assertEquals("System", saved.getCreatedBy());
        assertEquals(2, saved.getPositions().size());
        assertEquals(0, BigDecimal.valueOf(700.0).compareTo(saved.computeTotal()));
    }

    @Test
    void buildDashboardSnapshot_noPendingPlan_returnsEmptySnapshot() {
        BudgetDashboardSnapshot snapshot = service.buildDashboardSnapshot(List.of());

        assertEquals("Kein genehmigter Budgetplan", snapshot.planName());
        assertEquals("", snapshot.period());
        assertEquals(0, BigDecimal.ZERO.compareTo(snapshot.totalBudget()));
        assertEquals(0, BigDecimal.ZERO.compareTo(snapshot.totalSpent()));
        assertEquals(0, BigDecimal.ZERO.compareTo(snapshot.availableBudget()));
        assertEquals(0, snapshot.openRequests());
        assertTrue(snapshot.categoryProgresses().isEmpty());
    }

    @Test
    void buildDashboardSnapshot_pendingPlan_returnsTotalsAndProgressRows() {
        BudgetPlan plan = planWithPositions("Sommerfest", TODAY, NEXT_MONTH,
                new BudgetPosition("Events", bd(500.0)),
                new BudgetPosition("Material", bd(200.0)));

        plan.setStatus(BudgetStatus.APPROVED);
        repo.savedPlans.add(plan);

        BudgetDashboardSnapshot snapshot = service.buildDashboardSnapshot(List.of());

        assertEquals("Sommerfest", snapshot.planName());
        assertEquals(TODAY.format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")), snapshot.period());
        assertEquals(0, BigDecimal.valueOf(700.0).compareTo(snapshot.totalBudget()));
        assertEquals(0, BigDecimal.ZERO.compareTo(snapshot.totalSpent()));
        assertEquals(0, BigDecimal.valueOf(700.0).compareTo(snapshot.availableBudget()));
        assertEquals(0, snapshot.openRequests());
        assertEquals(2, snapshot.categoryProgresses().size());
        assertEquals("Events", snapshot.categoryProgresses().get(0).category());
        assertEquals(0, BigDecimal.valueOf(500.0).compareTo(snapshot.categoryProgresses().get(0).plannedAmount()));
    }

    // --- Helper methods ---

    private BudgetPlan planWithPositions(String title, LocalDate start, LocalDate end, BudgetPosition... positions) {
        BudgetPlan plan = new BudgetPlan(title, "", start, end);
        plan.setPositions(new ArrayList<>(List.of(positions)));
        return plan;
    }

    private static BigDecimal bd(double value) {
        return BigDecimal.valueOf(value);
    }

    // --- Stub repository ---

    static class StubBudgetPlanRepository extends BudgetPlanRepository {
        final List<BudgetPlan> savedPlans = new ArrayList<>();
        final List<BudgetPlan> updatedPlans = new ArrayList<>();

        StubBudgetPlanRepository() {
            super(true);
        }

        @Override
        public void save(BudgetPlan entity) {
            savedPlans.add(entity);
        }

        @Override
        public void update(BudgetPlan entity) {
            updatedPlans.add(entity);
        }

        @Override
        public List<BudgetPlan> findAll() {
            return savedPlans;
        }

        @Override
        public BudgetPlan findById(String id) {
            return savedPlans.stream()
                    .filter(p -> p.getId().equals(id))
                    .findFirst()
                    .orElse(null);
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
