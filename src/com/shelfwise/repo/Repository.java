package com.shelfwise.repo;

import com.shelfwise.model.Identifiable;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic repository: works for items, members and loans.
 * T must have an id of type ID (bounded type parameter).
 */
public interface Repository<T extends Identifiable<ID>, ID> {

    void save(T entity);

    Optional<T> findById(ID id);

    Collection<T> findAll();

    boolean delete(ID id);

    default boolean exists(ID id) {
        return findById(id).isPresent();
    }

    default int count() {
        return findAll().size();
    }

    /** Generic search using a lambda, eg.  repo.where(b -> b.getYear() > 2020) */
    default java.util.List<T> where(Predicate<? super T> condition) {
        return findAll().stream().filter(condition).collect(Collectors.toList());
    }
}
