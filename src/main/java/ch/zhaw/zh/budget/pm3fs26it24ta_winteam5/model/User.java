package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;

/**
 * Data model for a registered user in the BudgetPlan application.
 *
 * <p>A user represents a club member who can log in to the application
 * with role-based access permissions. Passwords are stored as SHA-256
 * hashes with individual salts for security.</p>
 *
 * <p>CSV persistence: {@code id,username,passwordHash,salt,firstName,lastName,role}</p>
 * 
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class User extends BaseModel {

    /** Unique username for login (3-20 characters, alphanumeric + underscore). */
    private String username;

    /** SHA-256 hash of the password combined with salt. */
    private String passwordHash;

    /** Random salt used for password hashing (UUID-based). */
    private String salt;

    /** User's first name. */
    private String firstName;

    /** User's last name. */
    private String lastName;

    /** Role determining access permissions in the application. */
    private UserRole role;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /**
     * Creates a new user with an auto-generated UUID.
     * Used when registering a new user.
     *
     * @param username      unique username for login
     * @param passwordHash  SHA-256 hash of password + salt
     * @param salt          random salt used for hashing
     * @param firstName     user's first name
     * @param lastName      user's last name
     * @param role          user's role (determines permissions)
     */
    public User(String username, String passwordHash, String salt, 
                String firstName, String lastName, UserRole role) {
        super();
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
    }

    /**
     * Creates a user with an existing ID.
     * Used when deserializing from CSV.
     *
     * @param id            existing UUID
     * @param username      unique username for login
     * @param passwordHash  SHA-256 hash of password + salt
     * @param salt          random salt used for hashing
     * @param firstName     user's first name
     * @param lastName      user's last name
     * @param role          user's role (determines permissions)
     */
    public User(String id, String username, String passwordHash, String salt,
                String firstName, String lastName, UserRole role) {
        super(id);
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
    }

    // -------------------------------------------------------------------------
    // Getters and Setters
    // -------------------------------------------------------------------------

    /**
     * Gets the username.
     * @return username (never {@code null})
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the username.
     * @param username the new username
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Gets the password hash.
     * @return SHA-256 hash (never {@code null})
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Sets the password hash.
     * @param passwordHash the new password hash
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Gets the salt used for password hashing.
     * @return salt string (never {@code null})
     */
    public String getSalt() {
        return salt;
    }

    /**
     * Sets the salt.
     * @param salt the new salt
     */
    public void setSalt(String salt) {
        this.salt = salt;
    }

    /**
     * Gets the first name.
     * @return first name (never {@code null})
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Sets the first name.
     * @param firstName the new first name
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /**
     * Gets the last name.
     * @return last name (never {@code null})
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Sets the last name.
     * @param lastName the new last name
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /**
     * Gets the user's role.
     * @return role (never {@code null})
     */
    public UserRole getRole() {
        return role;
    }

    /**
     * Sets the user's role.
     * @param role the new role
     */
    public void setRole(UserRole role) {
        this.role = role;
    }

    /**
     * Returns the user's full name.
     * @return "firstName lastName"
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    /**
     * Checks whether the given plain-text password matches this user's stored hash.
     *
     * @param password plain-text password to verify
     * @return {@code true} if the password matches, {@code false} otherwise
     */
    public boolean checkPassword(String password) {
        if (password == null) {
            return false;
        }
        return PasswordUtil.verifyPassword(password, this.salt, this.passwordHash);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + getId() +
                ", username='" + username + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", role=" + role +
                '}';
    }
}
