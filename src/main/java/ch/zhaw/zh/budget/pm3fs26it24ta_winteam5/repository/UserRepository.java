package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.util.Optional;
import java.util.logging.Logger;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.User;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;

/**
 * Repository for CSV-based persistence of users.
 *
 * <p>Handles serialization/deserialization of users to/from CSV format.
 * All file I/O operations are handled by {@link AbstractRepository}.</p>
 *
 * <p>On first initialization (when user.csv does not exist), this repository
 * automatically creates four demo users for testing purposes.</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class UserRepository extends AbstractRepository<User> implements IUserRepository {

    private static final Logger LOG = Logger.getLogger(UserRepository.class.getName());

    /**
     * Creates a repository with normal CSV initialization.
     */
    public UserRepository() {
        super();
    }

    /**
     * Constructor for unit tests that should not touch CSV files.
     *
     * @param skipFileInit if true, skips file initialization
     */
    protected UserRepository(boolean skipFileInit) {
        super(skipFileInit);
    }

    @Override
    protected String getCsvHeader() {
        return "id,username,passwordHash,salt,firstName,lastName,role";
    }

    @Override
    protected String serializeToCsv(User entity) {
        return CsvUtil.buildLine(
                entity.getId(),
                entity.getUsername(),
                entity.getPasswordHash(),
                entity.getSalt(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getRole().name()
        );
    }

    @Override
    protected User deserializeFromCsv(String line) {
        String[] fields = CsvUtil.parseLine(line);

        if (fields.length < 7) {
            throw new IllegalArgumentException(
                    "Invalid CSV row (too few fields): " + line);
        }

        String id = fields[0];
        String username = fields[1];
        String passwordHash = fields[2];
        String salt = fields[3];
        String firstName = fields[4];
        String lastName = fields[5];
        UserRole role = UserRole.valueOf(fields[6]);

        return new User(id, username, passwordHash, salt, firstName, lastName, role);
    }

    // -------------------------------------------------------------------------
    // Business-specific query methods
    // -------------------------------------------------------------------------

    /**
     * Finds a user by their username.
     *
     * <p>Usernames are unique, so this returns at most one user.</p>
     *
     * @param username the username to search for (case-sensitive)
     * @return an Optional containing the user if found, empty otherwise
     */
    public Optional<User> findByUsername(String username) {
        return findAll().stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst();
    }

    /**
     * Initializes the user database with four demo users.
     *
     * <p>This method is called automatically by the constructor if user.csv
     * does not exist. It creates users with the following credentials:</p>
     * <ul>
     *   <li>mitglied / mitglied123 (MITGLIED)</li>
     *   <li>kassierer / kassierer123 (KASSIERER)</li>
     *   <li>admin / admin123 (ADMIN)</li>
     *   <li>praesident / praesident123 (PRAESIDENT)</li>
     * </ul>
     *
     * <p>Passwords are properly hashed with individual salts.</p>
     */
    public void initializeDefaultUsers() {
        // Only initialize if the CSV file is empty (no users exist yet)
        if (!findAll().isEmpty()) {
            LOG.info("User database already initialized. Skipping default user creation.");
            return;
        }

        LOG.info("Initializing user database with demo users...");

        createDemoUser("mitglied", "mitglied123", "Mitglied", "Demo", UserRole.MITGLIED);
        createDemoUser("kassierer", "kassierer123", "Kassierer", "Demo", UserRole.KASSIERER);
        createDemoUser("admin", "admin123", "Admin", "Demo", UserRole.ADMIN);
        createDemoUser("praesident", "praesident123", "Präsident", "Demo", UserRole.PRAESIDENT);

        LOG.info("Successfully created 4 demo users.");
    }

    /**
     * Helper method to create and save a demo user with hashed password.
     *
     * @param username  the username
     * @param password  the plain-text password (will be hashed)
     * @param firstName the first name
     * @param lastName  the last name
     * @param role      the user role
     */
    private void createDemoUser(String username, String password, 
                                String firstName, String lastName, UserRole role) {
        String salt = PasswordUtil.generateSalt();
        String passwordHash = PasswordUtil.hashPassword(password, salt);
        User user = new User(username, passwordHash, salt, firstName, lastName, role);
        save(user);
        LOG.fine("Created demo user: " + username + " (" + role + ")");
    }
}
