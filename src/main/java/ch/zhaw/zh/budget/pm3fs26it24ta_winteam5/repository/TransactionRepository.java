package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * Repository for CSV-based persistence of transactions.
 *
 * <p>Handles serialization/deserialization of transactions to/from CSV format.
 * All file I/O operations are handled by {@link AbstractRepository}.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.1
 * @since 13.04.2026
 */
public class TransactionRepository extends AbstractRepository<Transaction> implements ITransactionRepository {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    public TransactionRepository() { super(); }

    /** For unit-test stubs — skips CSV file initialization. */
    protected TransactionRepository(boolean skipFileInit) { super(skipFileInit); }

    @Override
    protected String getCsvHeader() {
        return "id,amount,date,category,description,memberId,type,budgetPlanId,status,eventId,receiptId,reviewed,reviewedBy,reviewedAt,reviewComment";
    }

    @Override
    protected String serializeToCsv(Transaction entity) {
        return CsvUtil.buildLine(
                entity.getId(),
                entity.getAmount().toPlainString(),
                entity.getDate().format(DATE_FORMAT),
                entity.getCategory(),
                entity.getDescription() == null ? "" : entity.getDescription(),
                entity.getMemberId(),
                entity.getType().name(),
                entity.getBudgetPlanId(),
                entity.getStatus().name(),
                entity.getEventId(),
                entity.getReceiptId(),

                // UC-10 review fields
                String.valueOf(entity.isReviewed()),
                entity.getReviewedBy(),
                entity.getReviewedAt() != null ? entity.getReviewedAt().toString() : "",
                entity.getReviewComment()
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
        BigDecimal amount = new BigDecimal(fields[1].trim());
        LocalDate date = LocalDate.parse(fields[2], DATE_FORMAT);
        String category = fields[3];
        String description = fields[4];
        String memberId = fields[5];
        TransactionType type = TransactionType.valueOf(fields[6]);

        String budgetPlanId = fields.length >= 8 ? fields[7] : "";

        // Backward compat: rows written before status/eventId/receiptId columns existed
        TransactionStatus status = fields.length >= 9 && !fields[8].isBlank()
                ? TransactionStatus.valueOf(fields[8])
                : TransactionStatus.OPEN;

        String eventId = fields.length >= 10 ? fields[9] : "";
        String receiptId = fields.length >= 11 ? fields[10] : "";

        // UC-10 review fields.
        // Backward compatible: old CSV rows without these fields are treated as not reviewed.
        boolean reviewed = fields.length >= 12 && Boolean.parseBoolean(fields[11]);
        String reviewedBy = fields.length >= 13 ? fields[12] : "";

        LocalDateTime reviewedAt = null;
        if (fields.length >= 14 && fields[13] != null && !fields[13].isBlank()) {
            reviewedAt = LocalDateTime.parse(fields[13]);
        }

        String reviewComment = fields.length >= 15 ? fields[14] : "";

        Transaction t = new Transaction(id, amount, date, category, description, memberId, type);
        t.setBudgetPlanId(budgetPlanId);
        t.setStatus(status);
        t.setEventId(eventId);
        t.setReceiptId(receiptId);

        // UC-10 review values
        t.setReviewed(reviewed);
        t.setReviewedBy(reviewedBy);
        t.setReviewedAt(reviewedAt);
        t.setReviewComment(reviewComment);

        return t;
    }

    @Override
    public List<Transaction> findAllExpenses() {
        return findByType(TransactionType.EXPENSE);
    }

    @Override
    public List<Transaction> findByType(TransactionType type) {
        return findAll().stream()
                .filter(t -> t.getType() == type)
                .toList();
    }
}
