package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;

import java.util.List;

/**
 * Repository interface for {@link Category} persistence.
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public interface ICategoryRepository {

    void save(Category category);

    Category findById(String id);

    void update(Category category);

    List<Category> findAll();

    List<Category> findAllActive();
}
