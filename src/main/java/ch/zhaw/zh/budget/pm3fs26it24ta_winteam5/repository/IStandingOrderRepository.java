package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.StandingOrder;

/**
 * Repository interface for {@link StandingOrder} persistence.
 *
 * <p>Provides CRUD operations and a query for active orders used by the
 * standing-order processing pipeline.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public interface IStandingOrderRepository {

    /**
     * Persists a new standing order.
     *
     * @param order the order to save; must not be {@code null}
     */
    void save(StandingOrder order);

    /**
     * Finds a standing order by its unique identifier.
     *
     * @param id the UUID string of the order
     * @return the matching order, or {@code null} if not found
     */
    StandingOrder findById(String id);

    /**
     * Returns all standing orders regardless of their active status.
     *
     * @return list of all orders; never {@code null}
     */
    List<StandingOrder> findAll();

    /**
     * Persists changes to an existing standing order.
     *
     * @param order the order with updated values; must not be {@code null}
     */
    void update(StandingOrder order);

    /**
     * Removes a standing order from persistence.
     *
     * @param order the order to delete; must not be {@code null}
     */
    void delete(StandingOrder order);

    /**
     * Returns all standing orders whose {@code active} flag is {@code true}.
     *
     * @return list of active orders; never {@code null}
     */
    List<StandingOrder> findAllActive();
}
