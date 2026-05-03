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
    WEEKLY,

    /** Payment is triggered once per month. */
    MONTHLY,

    /** Payment is triggered once per year. */
    YEARLY
}
