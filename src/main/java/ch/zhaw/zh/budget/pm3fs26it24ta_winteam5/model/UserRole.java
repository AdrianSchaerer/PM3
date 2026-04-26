package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Available user roles in the minimal login implementation.
 *
 * <p>The role controls which actions are enabled after login.
 * In the current minimal version:</p>
 * <ul>
 *   <li>{@link #MITGLIED}: may record expenses</li>
 *   <li>{@link #KASSIERER}: may record income</li>
 *   <li>{@link #ADMIN}: Präsident / Freigabe und Vollzugriff</li>
 * </ul>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 19.04.2026
 */
public enum UserRole {

    /** Club member role with access to expense entry. */
    MITGLIED("Mitglied"),

    /** Treasurer role with access to income entry. */
    KASSIERER("Kassierer"),

    /** Administrative role with access to all actions. */
    ADMIN("Admin"),

    /** President role: receives budget plan notifications and approves/rejects plans. */
    PRAESIDENT("Präsident");

    /** Human-readable label shown in the UI. */
    private final String displayName;

    /**
     * Creates a role with its display label.
     *
     * @param displayName text shown to the user
     */
    UserRole(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the role name used in the header and dashboard.
     *
     * @return display label of the role
     */
    public String getDisplayName() {
        return displayName;
    }
}
