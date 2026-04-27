package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for {@link User} persistence.
 *
 * <p>Implementations may use CSV files, relational databases, or in-memory
 * stores (e.g., for unit-test stubs). Services depend only on this interface
 * so the underlying storage can be swapped without changing business logic.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public interface IUserRepository {

    void save(User user);

    User findById(String id);

    void update(User user);

    List<User> findAll();

    Optional<User> findByUsername(String username);
}
