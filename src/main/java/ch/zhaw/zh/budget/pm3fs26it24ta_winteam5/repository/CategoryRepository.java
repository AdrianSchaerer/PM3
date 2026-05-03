package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

import java.util.List;

/**
 * CSV-based repository for {@link Category} entities.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class CategoryRepository extends AbstractRepository<Category> implements ICategoryRepository {

    public CategoryRepository() { super(); }

    /** For unit-test stubs — skips CSV file initialization. */
    protected CategoryRepository(boolean skipFileInit) { super(skipFileInit); }

    @Override
    protected String getCsvHeader() {
        return "id,name,active";
    }

    @Override
    protected String serializeToCsv(Category category) {
        return CsvUtil.buildLine(
            category.getId(),
            category.getName(),
            String.valueOf(category.isActive())
        );
    }

    @Override
    protected Category deserializeFromCsv(String line) {
        String[] fields = CsvUtil.parseLine(line);
        if (fields.length < 3) throw new IllegalArgumentException("Invalid category CSV line: " + line);
        String id = fields[0];
        String name = fields[1];
        boolean active = Boolean.parseBoolean(fields[2]);
        return new Category(id, name, active);
    }

    public List<Category> findAllActive() {
        return findAll().stream().filter(Category::isActive).toList();
    }
}
