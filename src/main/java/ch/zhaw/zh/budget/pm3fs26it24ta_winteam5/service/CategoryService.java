package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.ICategoryRepository;

import java.util.List;

/**
 * Business logic for managing financial categories (UC-06).
 *
 * <p>Role check: only KASSIERER and ADMIN may create, edit, or deactivate categories.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class CategoryService {

    private final ICategoryRepository categoryRepository;

    public CategoryService(ICategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public void createCategory(UserRole role, String name) {
        checkRole(role);
        validateName(name);
        checkDuplicateName(name, null);
        categoryRepository.save(new Category(name));
    }

    public void updateCategory(UserRole role, Category category, String newName) {
        checkRole(role);
        validateName(newName);
        checkDuplicateName(newName, category.getId());
        category.setName(newName);
        categoryRepository.update(category);
    }

    public void deactivateCategory(UserRole role, Category category) {
        checkRole(role);
        category.setActive(false);
        categoryRepository.update(category);
    }

    public void reactivateCategory(UserRole role, Category category) {
        checkRole(role);
        category.setActive(true);
        categoryRepository.update(category);
    }

    public List<Category> loadAll() {
        return categoryRepository.findAll();
    }

    public List<String> loadActiveNames() {
        return categoryRepository.findAllActive().stream()
                .map(Category::getName)
                .toList();
    }

    private void checkRole(UserRole role) {
        if (role != UserRole.KASSIERER && role != UserRole.ADMIN) {
            throw new SecurityException("Nur Kassierer und Admin dürfen Kategorien verwalten.");
        }
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Kategoriename darf nicht leer sein.");
        }
        if (name.contains(":") || name.contains(";")) {
            throw new IllegalArgumentException("Kategoriename darf keine ':' oder ';' enthalten.");
        }
    }

    private void checkDuplicateName(String name, String excludeId) {
        boolean duplicate = categoryRepository.findAll().stream()
                .filter(c -> excludeId == null || !c.getId().equals(excludeId))
                .anyMatch(c -> c.getName().equalsIgnoreCase(name));
        if (duplicate) {
            throw new IllegalArgumentException("Eine Kategorie mit diesem Namen existiert bereits.");
        }
    }
}
