package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * CSV-based repository for {@link BudgetPlan} entities.
 *
 * <p>Budget positions are serialized as {@code Category1:100.00;Category2:200.00} within a single CSV field.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class BudgetPlanRepository extends AbstractRepository<BudgetPlan> implements IBudgetPlanRepository {

    public BudgetPlanRepository() { super(); }

    /** For unit-test stubs — skips CSV file initialization. */
    protected BudgetPlanRepository(boolean skipFileInit) { super(skipFileInit); }

    @Override
    protected String getCsvHeader() {
        return "id,title,event,startDate,endDate,positions,status,createdBy,reviewedBy,reviewComment";
    }

    @Override
    protected String serializeToCsv(BudgetPlan plan) {
        return CsvUtil.buildLine(
            plan.getId(),
            plan.getTitle(),
            plan.getEvent() != null ? plan.getEvent() : "",
            plan.getStartDate().toString(),
            plan.getEndDate().toString(),
            serializePositions(plan.getPositions()),
            plan.getStatus().name(),
            plan.getCreatedBy() != null ? plan.getCreatedBy() : "",
            plan.getReviewedBy(),
            plan.getReviewComment()
        );
    }

    @Override
    protected BudgetPlan deserializeFromCsv(String line) {
        String[] fields = CsvUtil.parseLine(line);
        if (fields.length < 8) throw new IllegalArgumentException("Invalid budget plan CSV line: " + line);

        String id = fields[0];
        String title = fields[1];
        String event = fields[2];
        LocalDate startDate = LocalDate.parse(fields[3]);
        LocalDate endDate = LocalDate.parse(fields[4]);
        List<BudgetPosition> positions = deserializePositions(fields[5]);
        BudgetStatus status = BudgetStatus.valueOf(fields[6]);
        String createdBy = fields[7];

        BudgetPlan plan = new BudgetPlan(id, title, event, startDate, endDate, positions, status, createdBy);

        // Backward compat: old rows had reviewComment at position 8, no reviewedBy
        if (fields.length == 9) {
            plan.setReviewComment(fields[8]);
        } else if (fields.length >= 10) {
            plan.setReviewedBy(fields[8]);
            plan.setReviewComment(fields[9]);
        }
        return plan;
    }

    private String serializePositions(List<BudgetPosition> positions) {
        if (positions == null || positions.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < positions.size(); i++) {
            BudgetPosition p = positions.get(i);
            sb.append(p.getCategory()).append(":").append(p.getTargetAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
            if (i < positions.size() - 1) sb.append(";");
        }
        return sb.toString();
    }

    private List<BudgetPosition> deserializePositions(String raw) {
        List<BudgetPosition> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) return result;
        for (String part : raw.split(";")) {
            int colon = part.lastIndexOf(':');
            if (colon < 0) continue;
            String category = part.substring(0, colon);
            BigDecimal amount = new BigDecimal(part.substring(colon + 1).trim());
            result.add(new BudgetPosition(category, amount));
        }
        return result;
    }
}
