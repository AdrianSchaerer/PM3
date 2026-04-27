package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.util.regex.Pattern;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.IUserRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;

/**
 * Service layer for user registration and management.
 *
 * <p>Provides business logic for user registration, including validation
 * of usernames, passwords, and other user data. Delegates data access
 * operations to {@link UserRepository}.</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class UserService {

    private final IUserRepository userRepository;

    /** Pattern for valid usernames: 3-20 characters, alphanumeric + underscore. */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    /** Minimum password length required for new registrations. */
    private static final int MIN_PASSWORD_LENGTH = 8;

    /** Pattern for valid names: 1+ characters, letters, spaces, hyphens. */
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-ZäöüÄÖÜß\\s-]{1,50}$");

    /**
     * Creates a new UserService with dependency injection.
     *
     * @param userRepository the repository for data access
     */
    public UserService(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Registers a new user in the system.
     *
     * <p>Validates all input data and creates a new user with a hashed password.
     * The password is never stored in plain text.</p>
     *
     * @param username  the desired username (3-20 chars, alphanumeric + underscore)
     * @param password  the plain-text password (min. 8 characters)
     * @param firstName the user's first name (1-50 chars, letters/spaces/hyphens)
     * @param lastName  the user's last name (1-50 chars, letters/spaces/hyphens)
     * @param role      the user's role (determines permissions)
     * @return the created User object (with hashed password)
     * @throws IllegalArgumentException if any validation fails
     */
    public User register(String username, String password, String firstName, 
                        String lastName, UserRole role) {
        // Validate all inputs
        validateUsername(username);
        validatePassword(password);
        validateName(firstName, "Vorname");
        validateName(lastName, "Nachname");

        if (role == null) {
            throw new IllegalArgumentException("Rolle darf nicht leer sein.");
        }

        // Check if username is already taken
        if (isUsernameTaken(username)) {
            throw new IllegalArgumentException("Benutzername bereits vergeben.");
        }

        // Hash password with random salt
        String salt = PasswordUtil.generateSalt();
        String passwordHash = PasswordUtil.hashPassword(password, salt);

        // Create and save user
        User user = new User(username, passwordHash, salt, firstName, lastName, role);
        userRepository.save(user);

        return user;
    }

    /**
     * Validates a username according to application rules.
     *
     * @param username the username to validate
     * @throws IllegalArgumentException if the username is invalid
     */
    public void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Benutzername darf nicht leer sein.");
        }

        String trimmed = username.trim();

        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            if (trimmed.length() < 3) {
                throw new IllegalArgumentException("Benutzername muss mindestens 3 Zeichen lang sein.");
            } else if (trimmed.length() > 20) {
                throw new IllegalArgumentException("Benutzername darf maximal 20 Zeichen lang sein.");
            } else {
                throw new IllegalArgumentException(
                    "Benutzername darf nur Buchstaben, Zahlen und Unterstriche enthalten.");
            }
        }
    }

    /**
     * Validates a password according to application security rules.
     *
     * @param password the password to validate
     * @throws IllegalArgumentException if the password is invalid
     */
    public void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Passwort darf nicht leer sein.");
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                "Passwort muss mindestens " + MIN_PASSWORD_LENGTH + " Zeichen lang sein.");
        }
    }

    /**
     * Validates a name (first or last name) according to application rules.
     *
     * @param name      the name to validate
     * @param fieldName the field name for error messages (e.g., "Vorname", "Nachname")
     * @throws IllegalArgumentException if the name is invalid
     */
    public void validateName(String name, String fieldName) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " darf nicht leer sein.");
        }

        String trimmed = name.trim();

        if (!NAME_PATTERN.matcher(trimmed).matches()) {
            if (trimmed.length() > 50) {
                throw new IllegalArgumentException(fieldName + " darf maximal 50 Zeichen lang sein.");
            } else {
                throw new IllegalArgumentException(
                    fieldName + " darf nur Buchstaben, Leerzeichen und Bindestriche enthalten.");
            }
        }
    }

    /**
     * Checks if a username is already taken.
     *
     * @param username the username to check
     * @return {@code true} if the username exists, {@code false} otherwise
     */
    public boolean isUsernameTaken(String username) {
        return userRepository.findByUsername(username).isPresent();
    }

    /**
     * Finds a user by their username.
     *
     * @param username the username to search for
     * @return the User object if found, {@code null} otherwise
     */
    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }
}
