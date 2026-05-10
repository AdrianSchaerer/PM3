package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPosition;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetStatus;

class BudgetPlanModelTest {

    @Test
    void computeTotal_sumsAllPositions() {
        BudgetPlan plan = new BudgetPlan(
                "Fest",
                "Sommerfest",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 31)
        );

        plan.setPositions(List.of(
            new BudgetPosition("Events", BigDecimal.valueOf(100.0)),
            new BudgetPosition("Material", BigDecimal.valueOf(250.0)),
            new BudgetPosition("Marketing", BigDecimal.valueOf(50.0))
        ));

        assertEquals(0, BigDecimal.valueOf(400.0).compareTo(plan.computeTotal()));
    }

    @Test
    void getReviewComment_nullValue_returnsEmptyString() {
        BudgetPlan plan = new BudgetPlan(
                "Fest",
                "Sommerfest",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 31)
        );

        plan.setReviewComment(null);

        assertEquals("", plan.getReviewComment());
    }

    @Test
    void toString_containsTitleAndStatusDisplayName() {
        BudgetPlan plan = new BudgetPlan(
                "Fest",
                "Sommerfest",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 31)
        );

        String result = plan.toString();

        assertTrue(result.contains("Fest"));
        assertTrue(result.contains(BudgetStatus.PENDING.getDisplayName()));
    }
}