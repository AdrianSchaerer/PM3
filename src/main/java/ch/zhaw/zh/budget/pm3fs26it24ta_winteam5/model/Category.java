package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

/**
 * Represents a financial category used to group transactions and budget positions.
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public class Category extends BaseModel {

    private String name;
    private boolean active;

    public Category(String name) {
        super();
        this.name = name;
        this.active = true;
    }

    public Category(String id, String name, boolean active) {
        super(id);
        this.name = name;
        this.active = active;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() { return name; }
}
