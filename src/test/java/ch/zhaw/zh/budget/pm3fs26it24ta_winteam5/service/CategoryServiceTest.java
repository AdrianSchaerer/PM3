package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTest {

    private StubCategoryRepository repo;
    private CategoryService service;

    @BeforeEach
    void setUp() {
        repo = new StubCategoryRepository();
        service = new CategoryService(repo);
    }

    @Test
    void createCategory_kassierer_succeeds() {
        service.createCategory(UserRole.KASSIERER, "Events");
        assertEquals(1, repo.savedCategories.size());
        assertEquals("Events", repo.savedCategories.get(0).getName());
        assertTrue(repo.savedCategories.get(0).isActive());
    }

    @Test
    void createCategory_admin_succeeds() {
        service.createCategory(UserRole.ADMIN, "Material");
        assertEquals(1, repo.savedCategories.size());
    }

    @Test
    void createCategory_mitglied_throwsSecurityException() {
        assertThrows(SecurityException.class,
                () -> service.createCategory(UserRole.MITGLIED, "Test"));
    }

    @Test
    void createCategory_praesident_throwsSecurityException() {
        assertThrows(SecurityException.class,
                () -> service.createCategory(UserRole.PRAESIDENT, "Test"));
    }

    @Test
    void createCategory_emptyName_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(UserRole.KASSIERER, ""));
    }

    @Test
    void createCategory_nameWithColon_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(UserRole.KASSIERER, "Bad:Name"));
    }

    @Test
    void createCategory_nameWithSemicolon_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(UserRole.KASSIERER, "Bad;Name"));
    }

    @Test
    void createCategory_duplicateName_throwsIllegalArgumentException() {
        repo.savedCategories.add(new Category("id-1", "Events", true));
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(UserRole.KASSIERER, "Events"));
    }

    @Test
    void deactivateCategory_setsActiveFalse() {
        Category cat = new Category("id-1", "Events", true);
        repo.savedCategories.add(cat);
        service.deactivateCategory(UserRole.KASSIERER, cat);
        assertFalse(cat.isActive());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void reactivateCategory_setsActiveTrue() {
        Category cat = new Category("id-1", "Events", false);
        repo.savedCategories.add(cat);
        service.reactivateCategory(UserRole.KASSIERER, cat);
        assertTrue(cat.isActive());
    }

    @Test
    void loadActiveNames_returnsOnlyActiveCategories() {
        repo.savedCategories.add(new Category("id-1", "Events", true));
        repo.savedCategories.add(new Category("id-2", "Material", false));
        repo.savedCategories.add(new Category("id-3", "Marketing", true));
        List<String> names = service.loadActiveNames();
        assertEquals(2, names.size());
        assertTrue(names.contains("Events"));
        assertTrue(names.contains("Marketing"));
        assertFalse(names.contains("Material"));
    }

    // --- Stub repository ---

    static class StubCategoryRepository extends CategoryRepository {
        final List<Category> savedCategories = new ArrayList<>();
        final List<Category> updatedCategories = new ArrayList<>();

        StubCategoryRepository() {
            super(true);
        }

        @Override
        public void save(Category entity) {
            savedCategories.add(entity);
        }

        @Override
        public void update(Category entity) {
            updatedCategories.add(entity);
        }

        @Override
        public List<Category> findAll() {
            return savedCategories;
        }

        @Override
        public List<Category> findAllActive() {
            return savedCategories.stream().filter(Category::isActive).toList();
        }
    }
}
