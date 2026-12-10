package com.garageflow.model;

import java.util.Objects;

/** Common identity behaviour of every persisted object. */
public abstract class BaseEntity {
    private Long id;

    public Long getId() {
        return id;
    }

    /** The id is assigned once, by the persistence layer. */
    public void setId(Long id) {
        if (this.id != null && !this.id.equals(id)) {
            throw new IllegalStateException("The id of a saved record cannot change");
        }
        this.id = id;
    }

    public boolean isNew() {
        return id == null;
    }

    /** @return short human readable name used in lists and messages */
    public abstract String displayName();

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other != null && getClass() == other.getClass() && id != null
                && Objects.equals(id, ((BaseEntity) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }

    @Override
    public String toString() {
        return displayName();
    }
}
