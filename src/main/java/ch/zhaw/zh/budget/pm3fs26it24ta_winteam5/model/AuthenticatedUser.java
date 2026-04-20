package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Simple authenticated user object for the login flow.
 *
 * <p>Stores the display name and assigned role of the currently logged-in user.
 * The object is passed from the login controller to the main controller after
 * successful authentication.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 19.04.2026
 */
public class AuthenticatedUser {

    /** Display name shown in the application header. */
    private final String username;

    /** Assigned application role of the logged-in user. */
    private final UserRole role;

    /**
     * Creates a new authenticated user.
     *
     * @param username display name shown in the UI
     * @param role assigned role of the user
     */
    public AuthenticatedUser(String username, UserRole role) {
        this.username = username;
        this.role = role;
    }

    /**
     * Returns the display name of the logged-in user.
     *
     * @return username to display in the header
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the assigned user role.
     *
     * @return role of the authenticated user
     */
    public UserRole getRole() {
        return role;
    }
}
