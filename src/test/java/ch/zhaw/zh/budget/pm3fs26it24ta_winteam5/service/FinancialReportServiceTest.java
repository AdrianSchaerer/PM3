package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FinancialReportServiceTest {

    private StubTransactionRepo repo;
    private TransactionService service;

    @BeforeEach
    void setUp() {
        repo = new StubTransactionRepo();
        service = new TransactionService(repo);
    }

    @Test
    void computeTotalIncome_sumsOnlyActiveIncomeTransactions() {
        repo.transactions.add(income(100.0, "Events"));
        repo.transactions.add(income(200.0, "Mitgliederbeiträge"));
        repo.transactions.add(expense(50.0, "Events"));
        Transaction cancelled = income(999.0, "Events");
        cancelled.setStatus(TransactionStatus.CANCELLED);
        repo.transactions.add(cancelled);

        assertEquals(0, BigDecimal.valueOf(300.0).compareTo(service.computeTotalIncome()));
    }

    @Test
    void computeTotalExpense_sumsOnlyActiveExpenseTransactions() {
        repo.transactions.add(expense(150.0, "Material"));
        repo.transactions.add(expense(50.0, "Marketing"));
        repo.transactions.add(income(500.0, "Events"));
        Transaction cancelled = expense(999.0, "Material");
        cancelled.setStatus(TransactionStatus.CANCELLED);
        repo.transactions.add(cancelled);

        assertEquals(0, BigDecimal.valueOf(200.0).compareTo(service.computeTotalExpense()));
    }

    @Test
    void computeExpenseByCategory_groupsCorrectly() {
        repo.transactions.add(expense(100.0, "Events"));
        repo.transactions.add(expense(50.0, "Events"));
        repo.transactions.add(expense(200.0, "Material"));
        repo.transactions.add(income(500.0, "Events"));

        Map<String, BigDecimal> result = service.computeExpenseByCategory();

        assertEquals(2, result.size());
        assertEquals(0, BigDecimal.valueOf(150.0).compareTo(result.get("Events")));
        assertEquals(0, BigDecimal.valueOf(200.0).compareTo(result.get("Material")));
        assertNull(result.get("Einnahmen"));
    }

    @Test
    void computeExpenseByCategory_blankCategoryFallsBackToSonstige() {
        repo.transactions.add(expense(75.0, ""));
        repo.transactions.add(expense(25.0, null));

        Map<String, BigDecimal> result = service.computeExpenseByCategory();

        assertTrue(result.containsKey("Sonstige"));
        assertEquals(0, BigDecimal.valueOf(100.0).compareTo(result.get("Sonstige")));
    }

    @Test
    void computeExpenseByCategory_excludesCancelledTransactions() {
        repo.transactions.add(expense(100.0, "Events"));
        Transaction cancelled = expense(500.0, "Events");
        cancelled.setStatus(TransactionStatus.CANCELLED);
        repo.transactions.add(cancelled);

        Map<String, BigDecimal> result = service.computeExpenseByCategory();

        assertEquals(0, BigDecimal.valueOf(100.0).compareTo(result.get("Events")));
    }

    @Test
    void computeTotalIncome_emptyRepo_returnsZero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(service.computeTotalIncome()));
    }

    @Test
    void computeTotalExpense_emptyRepo_returnsZero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(service.computeTotalExpense()));
    }

    // ---- helpers ----

    private Transaction income(double amount, String category) {
        return new Transaction(BigDecimal.valueOf(amount), LocalDate.now(), category, "", "user1", TransactionType.INCOME);
    }

    private Transaction expense(double amount, String category) {
        return new Transaction(BigDecimal.valueOf(amount), LocalDate.now(), category, "", "user1", TransactionType.EXPENSE);
    }

    static class StubTransactionRepo extends TransactionRepository {
        final List<Transaction> transactions = new ArrayList<>();

        @Override
        public List<Transaction> findAll() {
            return transactions;
        }
    }
}
