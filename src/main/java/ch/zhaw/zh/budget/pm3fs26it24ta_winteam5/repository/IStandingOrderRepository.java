package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;

public interface IStandingOrderRepository {
    void save(StandingOrder order);
    StandingOrder findById(String id);
    List<StandingOrder> findAll();
    void update(StandingOrder order);
    void delete(StandingOrder order);
    List<StandingOrder> findAllActive();
}
