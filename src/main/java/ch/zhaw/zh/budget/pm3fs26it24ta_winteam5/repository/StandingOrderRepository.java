package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.IntervalType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * CSV-based persistence for {@link StandingOrder} entities.
 *
 * <p>CSV format:
 * {@code id,description,amount,category,intervalType,startDate,createdBy,active,type,lastExecuted}</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 04.05.2026
 */
public class StandingOrderRepository extends AbstractRepository<StandingOrder>
        implements IStandingOrderRepository {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    public StandingOrderRepository() { super(); }

    /** For unit-test stubs — skips CSV file initialization. */
    protected StandingOrderRepository(boolean skipFileInit) { super(skipFileInit); }

    @Override
    protected String getCsvHeader() {
        return "id,description,amount,category,intervalType,startDate,createdBy,active,type,lastExecuted,budgetPlanId";
    }

    @Override
    protected String serializeToCsv(StandingOrder entity) {
        return CsvUtil.buildLine(
                entity.getId(),
                entity.getDescription(),
                entity.getAmount().toPlainString(),
                entity.getCategory(),
                entity.getIntervalType().name(),
                entity.getStartDate().format(DATE_FORMAT),
                entity.getCreatedBy(),
                String.valueOf(entity.isActive()),
                entity.getType().name(),
                entity.getLastExecuted() != null ? entity.getLastExecuted().format(DATE_FORMAT) : "",
                entity.getBudgetPlanId()
        );
    }

    @Override
    protected StandingOrder deserializeFromCsv(String line) {
        String[] fields = CsvUtil.parseLine(line);

        if (fields.length < 9) {
            throw new IllegalArgumentException("Invalid CSV row (too few fields): " + line);
        }

        String id             = fields[0];
        String description    = fields[1];
        BigDecimal amount      = new BigDecimal(fields[2].trim());
        String category       = fields[3];
        IntervalType interval = IntervalType.valueOf(fields[4]);
        LocalDate startDate   = LocalDate.parse(fields[5], DATE_FORMAT);
        String createdBy      = fields[6];
        boolean active        = Boolean.parseBoolean(fields[7]);
        TransactionType type  = TransactionType.valueOf(fields[8]);
        LocalDate lastExecuted = fields.length >= 10 && !fields[9].isBlank()
                ? LocalDate.parse(fields[9], DATE_FORMAT) : null;
        String budgetPlanId   = fields.length >= 11 ? fields[10] : "";

        return new StandingOrder(id, description, amount, category, interval,
                startDate, createdBy, active, type, lastExecuted, budgetPlanId);
    }

    @Override
    public List<StandingOrder> findAllActive() {
        return findAll().stream().filter(StandingOrder::isActive).toList();
    }
}
