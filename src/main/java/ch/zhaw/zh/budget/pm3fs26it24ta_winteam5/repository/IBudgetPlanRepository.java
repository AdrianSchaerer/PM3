package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BudgetPlan;

import java.util.List;

/**
 * Repository interface for {@link BudgetPlan} persistence.
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public interface IBudgetPlanRepository {

    void save(BudgetPlan plan);

    BudgetPlan findById(String id);

    void update(BudgetPlan plan);

    List<BudgetPlan> findAll();
}
