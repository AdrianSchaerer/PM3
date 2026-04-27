package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Category;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.CategoryRepository;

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
    void createCategory_duplicateNameDifferentCase_throwsIllegalArgumentException() {
        repo.savedCategories.add(new Category("id-1", "Events", true));
        assertThrows(IllegalArgumentException.class,
                () -> service.createCategory(UserRole.KASSIERER, "events"));
    }

    @Test
    void updateCategory_validName_updatesCategory() {
        Category cat = new Category("id-1", "Events", true);
        repo.savedCategories.add(cat);

        service.updateCategory(UserRole.KASSIERER, cat, "Material");

        assertEquals("Material", cat.getName());
        assertEquals(1, repo.updatedCategories.size());
        assertSame(cat, repo.updatedCategories.get(0));
    }

    @Test
    void updateCategory_admin_succeeds() {
        Category cat = new Category("id-1", "Events", true);
        repo.savedCategories.add(cat);

        service.updateCategory(UserRole.ADMIN, cat, "Marketing");

        assertEquals("Marketing", cat.getName());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_mitglied_throwsSecurityException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(SecurityException.class,
                () -> service.updateCategory(UserRole.MITGLIED, cat, "Material"));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_praesident_throwsSecurityException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(SecurityException.class,
                () -> service.updateCategory(UserRole.PRAESIDENT, cat, "Material"));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_emptyName_throwsIllegalArgumentException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCategory(UserRole.KASSIERER, cat, ""));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_nameWithColon_throwsIllegalArgumentException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCategory(UserRole.KASSIERER, cat, "Bad:Name"));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_nameWithSemicolon_throwsIllegalArgumentException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCategory(UserRole.KASSIERER, cat, "Bad;Name"));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_sameNameSameCategory_succeeds() {
        Category cat = new Category("id-1", "Events", true);
        repo.savedCategories.add(cat);

        assertDoesNotThrow(() ->
                service.updateCategory(UserRole.KASSIERER, cat, "Events"));

        assertEquals("Events", cat.getName());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_duplicateNameOtherCategory_throwsIllegalArgumentException() {
        Category cat1 = new Category("id-1", "Events", true);
        Category cat2 = new Category("id-2", "Material", true);
        repo.savedCategories.add(cat1);
        repo.savedCategories.add(cat2);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCategory(UserRole.KASSIERER, cat1, "Material"));

        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void updateCategory_duplicateNameOtherCategoryDifferentCase_throwsIllegalArgumentException() {
        Category cat1 = new Category("id-1", "Events", true);
        Category cat2 = new Category("id-2", "Material", true);
        repo.savedCategories.add(cat1);
        repo.savedCategories.add(cat2);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateCategory(UserRole.KASSIERER, cat1, "material"));

        assertEquals(0, repo.updatedCategories.size());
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
    void deactivateCategory_admin_setsActiveFalse() {
        Category cat = new Category("id-1", "Events", true);
        repo.savedCategories.add(cat);

        service.deactivateCategory(UserRole.ADMIN, cat);

        assertFalse(cat.isActive());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void deactivateCategory_mitglied_throwsSecurityException() {
        Category cat = new Category("id-1", "Events", true);

        assertThrows(SecurityException.class,
                () -> service.deactivateCategory(UserRole.MITGLIED, cat));

        assertTrue(cat.isActive());
        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void reactivateCategory_setsActiveTrue() {
        Category cat = new Category("id-1", "Events", false);
        repo.savedCategories.add(cat);
        service.reactivateCategory(UserRole.KASSIERER, cat);
        assertTrue(cat.isActive());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void reactivateCategory_admin_setsActiveTrue() {
        Category cat = new Category("id-1", "Events", false);
        repo.savedCategories.add(cat);

        service.reactivateCategory(UserRole.ADMIN, cat);

        assertTrue(cat.isActive());
        assertEquals(1, repo.updatedCategories.size());
    }

    @Test
    void reactivateCategory_praesident_throwsSecurityException() {
        Category cat = new Category("id-1", "Events", false);

        assertThrows(SecurityException.class,
                () -> service.reactivateCategory(UserRole.PRAESIDENT, cat));

        assertFalse(cat.isActive());
        assertEquals(0, repo.updatedCategories.size());
    }

    @Test
    void loadAll_returnsAllCategories() {
        Category cat1 = new Category("id-1", "Events", true);
        Category cat2 = new Category("id-2", "Material", false);
        repo.savedCategories.add(cat1);
        repo.savedCategories.add(cat2);

        List<Category> result = service.loadAll();

        assertEquals(2, result.size());
        assertTrue(result.contains(cat1));
        assertTrue(result.contains(cat2));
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