package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetCategoryProgress;

class BudgetCategoryProgressTest {

    @Test
    void utilizationRatio_withPlannedAmount_returnsActualDividedByPlanned() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.valueOf(200.0), BigDecimal.valueOf(50.0));

        assertEquals(0.25, progress.utilizationRatio(), 0.001);
    }

    @Test
    void utilizationRatio_zeroPlannedAndNoActual_returnsZero() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(0.0, progress.utilizationRatio(), 0.001);
    }

    @Test
    void utilizationRatio_zeroPlannedButActualExists_returnsOne() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.ZERO, BigDecimal.valueOf(50.0));

        assertEquals(1.0, progress.utilizationRatio(), 0.001);
    }

    @Test
    void isOverBudget_actualAbovePlanned_returnsTrue() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.valueOf(100.0), BigDecimal.valueOf(150.0));

        assertTrue(progress.isOverBudget());
    }

    @Test
    void isOverBudget_actualBelowPlanned_returnsFalse() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.valueOf(100.0), BigDecimal.valueOf(80.0));

        assertFalse(progress.isOverBudget());
    }

    @Test
    void remainingAmount_returnsPlannedMinusActual() {
        BudgetCategoryProgress progress = new BudgetCategoryProgress("Events", BigDecimal.valueOf(100.0), BigDecimal.valueOf(30.0));

        assertEquals(0, BigDecimal.valueOf(70.0).compareTo(progress.remainingAmount()));
    }
}