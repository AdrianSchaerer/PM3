package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.IntervalType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.IStandingOrderRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.ITransactionRepository;

/**
 * Business logic for standing orders (UC-07).
 *
 * <p>Saves recurring payment definitions and generates the corresponding
 * {@link Transaction} booking entries whenever an order falls due.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 04.05.2026
 */
public class StandingOrderService {

    private final IStandingOrderRepository repository;
    private final ITransactionRepository transactionRepository;

    public StandingOrderService(IStandingOrderRepository repository,
                                ITransactionRepository transactionRepository) {
        this.repository = repository;
        this.transactionRepository = transactionRepository;
    }

    public void save(StandingOrder order) {
        if (order == null) {
            throw new IllegalArgumentException("Dauerauftrag darf nicht null sein.");
        }
        repository.save(order);
    }

    public void update(StandingOrder order) {
        repository.update(order);
    }

    public void delete(StandingOrder order) {
        repository.delete(order);
    }

    public List<StandingOrder> loadAll() {
        return repository.findAll();
    }

    public StandingOrder findById(String id) {
        return repository.findById(id);
    }

    /**
     * Processes all active standing orders and generates booking entries for every
     * interval period that has passed up to and including {@code today}.
     *
     * @param today     the reference date (usually {@link LocalDate#now()})
     * @param executedBy the user ID to attribute the generated transactions to
     * @return all newly created transactions
     */
    public List<Transaction> processAllDueOrders(LocalDate today, String executedBy) {
        List<Transaction> generated = new ArrayList<>();
        for (StandingOrder order : repository.findAllActive()) {
            generated.addAll(generateDueTransactions(order, today, executedBy));
        }
        return generated;
    }

    /**
     * Generates all overdue booking entries for a single standing order and
     * advances its {@code lastExecuted} date accordingly.
     */
    public List<Transaction> generateDueTransactions(StandingOrder order, LocalDate today,
                                                      String executedBy) {
        List<Transaction> result = new ArrayList<>();
        LocalDate nextDate = order.computeNextExecution();

        while (!nextDate.isAfter(today)) {
            Transaction txn = new Transaction(
                    order.getAmount(),
                    nextDate,
                    order.getCategory(),
                    "Dauerauftrag: " + order.getDescription(),
                    executedBy,
                    order.getType()
            );
            txn.setBudgetPlanId(order.getBudgetPlanId());
            transactionRepository.save(txn);
            order.setLastExecuted(nextDate);
            repository.update(order);
            result.add(txn);

            nextDate = order.computeNextExecution();
        }
        return result;
    }

    public void validateOrder(String description, BigDecimal amount, String category,
                              IntervalType intervalType, LocalDate startDate,
                              TransactionType type, String budgetPlanId) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Bezeichnung darf nicht leer sein.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Betrag muss grösser als 0 sein.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Kategorie darf nicht leer sein.");
        }
        if (intervalType == null) {
            throw new IllegalArgumentException("Intervall muss ausgewählt werden.");
        }
        if (startDate == null) {
            throw new IllegalArgumentException("Startdatum darf nicht leer sein.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Typ muss ausgewählt werden.");
        }
        if (budgetPlanId == null || budgetPlanId.isBlank()) {
            throw new IllegalArgumentException("Projekt muss ausgewählt werden.");
        }
    }
}
