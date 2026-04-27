package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;

import java.util.List;

/**
 * Repository interface for {@link Transaction} persistence.
 *
 * <p>Note: transactions must never be deleted. Use
 * {@link ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus#CANCELLED} and
 * {@link #update(Transaction)} to void a transaction.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public interface ITransactionRepository {

    void save(Transaction transaction);

    Transaction findById(String id);

    void update(Transaction transaction);

    List<Transaction> findAll();

    List<Transaction> findAllExpenses();

    List<Transaction> findByType(TransactionType type);
}
