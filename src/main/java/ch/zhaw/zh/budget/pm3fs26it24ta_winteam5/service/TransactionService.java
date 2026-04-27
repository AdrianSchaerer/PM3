package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.time.LocalDate;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;

/**
 * Service layer for transaction business logic.
 *
 * <p>Delegates data access operations to {@link TransactionRepository}
 * and provides business-specific methods for transaction management.</p>
 *
 * <p>Currently implemented operations: <strong>Create</strong> and
 * <strong>Read</strong> (UC-02). Update and Delete follow in later sprints.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public class TransactionService {

    private final TransactionRepository repository;

    /**
     * Creates a new TransactionService with dependency injection.
     *
     * @param repository the repository for data access
     */
    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    /**
     * Saves a new transaction.
     *
     * @param transaction the transaction to save (must not be {@code null})
     * @throws IllegalArgumentException if the transaction is {@code null}
     */
    public void save(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Saves a new income transaction.
     *
     * @param transaction the income transaction to save (must not be {@code null})
     */
    public void createIncome(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Loads all transactions of type {@link TransactionType#EXPENSE}.
     *
     * @return list of all expenses (oldest first); never {@code null}
     */
    public List<Transaction> loadAllExpenses() {
        return repository.findAllExpenses();
    }

    /**
     * Loads all transactions of type {@link TransactionType#INCOME}.
     *
     * @return list of all income transactions (oldest first); never {@code null}
     */
    public List<Transaction> loadAllIncomes() {
        return repository.findByType(TransactionType.INCOME);
    }

    /**
     * Loads all transactions of a specific type.
     *
     * @param type the desired transaction type
     * @return list of filtered transactions; never {@code null}
     */
    public List<Transaction> loadByType(TransactionType type) {
        return repository.findByType(type);
    }

    /**
     * Loads all transactions (regardless of type).
     *
     * @return list of all transactions; never {@code null}
     */
    public List<Transaction> loadAll() {
        return repository.findAll();
    }

    /**
     * Finds a transaction by its ID.
     *
     * @param id the transaction ID
     * @return the transaction, or {@code null} if not found
     */
    public Transaction findById(String id) {
        return repository.findById(id);
    }

    /**
     * Calculates the current club balance (Income - Expenses).
     *
     * @return current balance in CHF
     */
    public double getCurrentBalance() {
        List<Transaction> all = loadAll();
        double balance = 0.0;
        for (Transaction t : all) {
            if (t.getType() == TransactionType.INCOME) {
                balance += t.getAmount();
            } else {
                balance -= t.getAmount();
            }
        }
        return balance;
    }

    /**
     * Gets the total count of transactions for the current year.
     *
     * @return count of transactions in current year
     */
    public int getYearlyTransactionCount() {
        int currentYear = LocalDate.now().getYear();
        return (int) loadAll().stream()
                .filter(t -> t.getDate() != null && t.getDate().getYear() == currentYear)
                .count();
    }

    /**
     * Deletes a transaction.
     *
     * @param transaction the transaction to delete
     */
    public void delete(Transaction transaction) {
        repository.delete(transaction);
    }
}
