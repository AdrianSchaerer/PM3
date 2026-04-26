package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.UserRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private StubUserRepository repo;
    private UserService service;

    @BeforeEach
    void setUp() {
        repo = new StubUserRepository();
        service = new UserService(repo);
    }

    @Test
    void register_validUser_savesAndReturnsHashedUser() {
        User created = service.register("new_user", "strongPass1", "Max", "Muster", UserRole.MITGLIED);

        assertEquals(1, repo.savedUsers.size());
        assertSame(created, repo.savedUsers.get(0));
        assertEquals("new_user", created.getUsername());
        assertEquals("Max", created.getFirstName());
        assertEquals("Muster", created.getLastName());
        assertEquals(UserRole.MITGLIED, created.getRole());
        assertNotNull(created.getSalt());
        assertFalse(created.getSalt().isBlank());
        assertNotEquals("strongPass1", created.getPasswordHash());
        assertEquals(64, created.getPasswordHash().length());
        assertTrue(PasswordUtil.verifyPassword("strongPass1", created.getSalt(), created.getPasswordHash()));
    }

    @Test
    void register_duplicateUsername_throwsIllegalArgumentException() {
        repo.existingUsers.add(new User("existing", "hash", "salt", "Eva", "Alt", UserRole.KASSIERER));

        assertThrows(IllegalArgumentException.class,
                () -> service.register("existing", "strongPass1", "Max", "Muster", UserRole.MITGLIED));

        assertEquals(0, repo.savedUsers.size());
    }

    @Test
    void register_nullRole_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register("newuser", "strongPass1", "Max", "Muster", null));
    }

    @Test
    void validateUsername_empty_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateUsername("   "));
    }

    @Test
    void validateUsername_tooShort_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateUsername("ab"));
    }

    @Test
    void validateUsername_invalidCharacter_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateUsername("bad-user"));
    }

    @Test
    void validatePassword_tooShort_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validatePassword("short"));
    }

    @Test
    void validatePassword_minLength_ok() {
        assertDoesNotThrow(() -> service.validatePassword("12345678"));
    }

    @Test
    void validateName_invalidCharacters_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.validateName("John3", "Vorname"));
    }

    @Test
    void validateName_tooLong_throwsIllegalArgumentException() {
        String longName = "a".repeat(51);
        assertThrows(IllegalArgumentException.class, () -> service.validateName(longName, "Nachname"));
    }

    @Test
    void isUsernameTaken_existingAndMissingUser_returnsExpectedValues() {
        repo.existingUsers.add(new User("alice", "hash", "salt", "Alice", "Example", UserRole.ADMIN));

        assertTrue(service.isUsernameTaken("alice"));
        assertFalse(service.isUsernameTaken("bob"));
    }

    @Test
    void findByUsername_foundAndMissing_returnsUserOrNull() {
        User alice = new User("alice", "hash", "salt", "Alice", "Example", UserRole.ADMIN);
        repo.existingUsers.add(alice);

        assertSame(alice, service.findByUsername("alice"));
        assertNull(service.findByUsername("unknown"));
    }

    static class StubUserRepository extends UserRepository {
        final List<User> existingUsers = new ArrayList<>();
        final List<User> savedUsers = new ArrayList<>();

        StubUserRepository() {
            super(true);
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return existingUsers.stream()
                    .filter(u -> u.getUsername().equals(username))
                    .findFirst();
        }

        @Override
        public void save(User entity) {
            savedUsers.add(entity);
            existingUsers.add(entity);
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(existingUsers);
        }
    }
}
