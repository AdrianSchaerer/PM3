package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model;

import java.util.UUID;

public abstract class BaseModel {
    private final String id;

    /**
     * Creates a new entity with an auto-generated UUID.
     */
    public BaseModel() {
        this.id = UUID.randomUUID().toString();
    }

    /**
     * Creates an entity with an existing ID (e.g., when loading from CSV).
     *
     * @param id the existing ID
     */
    protected BaseModel(String id) {
        this.id = id;
    }

    /** @return unique ID of the entity */
    public String getId() {
        return id;
    }
}
