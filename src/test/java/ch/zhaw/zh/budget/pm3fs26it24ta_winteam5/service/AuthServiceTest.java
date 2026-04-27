package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.AuthenticatedUser;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.UserRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @Test
    void authenticate_validCredentials_returnsAuthenticatedUser() {
        StubUserRepository repo = new StubUserRepository();
        String salt = "test-salt";
        String hash = PasswordUtil.hashPassword("secret123", salt);

        repo.users.add(new User("max", hash, salt, "Max", "Muster", UserRole.KASSIERER));

        AuthService service = new AuthService(repo);

        AuthenticatedUser result = service.authenticate(" max ", " secret123 ");

        assertNotNull(result);
        assertEquals("max", result.getUsername());
        assertEquals(UserRole.KASSIERER, result.getRole());
    }

    @Test
    void authenticate_wrongPassword_returnsNull() {
        StubUserRepository repo = new StubUserRepository();
        String salt = "test-salt";
        String hash = PasswordUtil.hashPassword("secret123", salt);

        repo.users.add(new User("max", hash, salt, "Max", "Muster", UserRole.KASSIERER));

        AuthService service = new AuthService(repo);

        assertNull(service.authenticate("max", "wrongPassword"));
    }

    @Test
    void authenticate_unknownUser_returnsNull() {
        AuthService service = new AuthService(new StubUserRepository());

        assertNull(service.authenticate("unknown", "secret123"));
    }

    @Test
    void authenticate_nullUsername_returnsNull() {
        AuthService service = new AuthService(new StubUserRepository());

        assertNull(service.authenticate(null, "secret123"));
    }

    @Test
    void authenticate_nullPassword_returnsNull() {
        AuthService service = new AuthService(new StubUserRepository());

        assertNull(service.authenticate("max", null));
    }

    static class StubUserRepository extends UserRepository {
        final List<User> users = new ArrayList<>();

        StubUserRepository() {
            super(true);
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return users.stream()
                    .filter(u -> u.getUsername().equals(username))
                    .findFirst();
        }
    }
}