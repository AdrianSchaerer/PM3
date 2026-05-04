package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Recurrence interval for standing orders (Daueraufträge).
 *
 * @author Team 5
 * @version 1.0
 * @since 27.04.2026
 */
public enum IntervalType {

    /** Payment is triggered once per week. */
    WEEKLY("Wöchentlich"),

    /** Payment is triggered once per month. */
    MONTHLY("Monatlich"),

    /** Payment is triggered once per year. */
    YEARLY("Jährlich");

    private final String displayName;

    IntervalType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
