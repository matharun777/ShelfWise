package com.shelfwise.model;

/** Anything that can be stored in a Repository has an id. Generic in the id type. */
public interface Identifiable<ID> {
    ID getId();
}
