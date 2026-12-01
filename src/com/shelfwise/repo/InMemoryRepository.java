package com.shelfwise.repo;

import com.shelfwise.model.Identifiable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** HashMap-backed repository. LinkedHashMap keeps insertion order for nicer listings. */
public class InMemoryRepository<T extends Identifiable<ID>, ID> implements Repository<T, ID> {

    private final Map<ID, T> store = new LinkedHashMap<>();

    @Override
    public void save(T entity) {
        store.put(entity.getId(), entity);
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Collection<T> findAll() {
        return Collections.unmodifiableCollection(store.values());
    }

    @Override
    public boolean delete(ID id) {
        return store.remove(id) != null;
    }

    public void clear() {
        store.clear();
    }
}
