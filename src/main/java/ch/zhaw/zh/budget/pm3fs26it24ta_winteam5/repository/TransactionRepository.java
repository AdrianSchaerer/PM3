package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * Repository for CSV-based persistence of transactions.
 *
 * <p>Handles serialization/deserialization of transactions to/from CSV format.
 * All file I/O operations are handled by {@link AbstractRepository}.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 13.04.2026
 */
public class TransactionRepository extends AbstractRepository<Transaction> {

    /** Date format for CSV serialization (ISO 8601). */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    protected String getCsvHeader() {
        return "id,amount,date,category,description,memberId,type,planId";
    }

    @Override
    protected String serializeToCsv(Transaction entity) {
        return CsvUtil.buildLine(
                entity.getId(),
                String.valueOf(entity.getAmount()),
                entity.getDate().format(DATE_FORMAT),
                entity.getCategory(),
                entity.getDescription() == null ? "" : entity.getDescription(),
                entity.getMemberId(),
                entity.getType().name(),
                entity.getPlanId() == null ? "" : entity.getPlanId()
        );
    }

    @Override
    protected Transaction deserializeFromCsv(String line) {
        String[] fields = CsvUtil.parseLine(line);

        if (fields.length < 7) {
            throw new IllegalArgumentException(
                    "Invalid CSV row (too few fields): " + line);
        }

        String id = fields[0];
        double amount = Double.parseDouble(fields[1]);
        LocalDate date = LocalDate.parse(fields[2], DATE_FORMAT);
        String category = fields[3];
        String description = fields[4];
        String memberId = fields[5];
        TransactionType type = TransactionType.valueOf(fields[6]);
        String planId = fields.length >= 8 ? fields[7] : "";

        return new Transaction(id, amount, date, category, description, memberId, type, planId);
    }

    // -------------------------------------------------------------------------
    // Business-specific query methods
    // -------------------------------------------------------------------------

    /**
     * Loads all transactions of type {@link TransactionType#EXPENSE}.
     *
     * @return list of all expenses (oldest first); never {@code null}
     */
    public List<Transaction> findAllExpenses() {
        return findByType(TransactionType.EXPENSE);
    }

    /**
     * Loads all transactions of a specific type.
     *
     * @param type the desired transaction type
     * @return list of filtered transactions; never {@code null}
     */
    public List<Transaction> findByType(TransactionType type) {
        return findAll().stream()
                .filter(t -> t.getType() == type)
                .toList();
    }
}
