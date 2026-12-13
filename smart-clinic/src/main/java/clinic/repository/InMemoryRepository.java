package clinic.repository;

import clinic.exception.ClinicException;
import java.util.*;

/** Thread-safe map-backed repository: used for tests and as automatic fallback when no DB is reachable. */
public class InMemoryRepository<T extends Identifiable<ID>, ID> implements Repository<T, ID> {
    protected final Map<ID, T> store = new LinkedHashMap<>();
    @Override public synchronized void save(T item) throws ClinicException { store.put(item.getId(), item); }
    @Override public synchronized Optional<T> findById(ID id) { return Optional.ofNullable(store.get(id)); }
    @Override public synchronized List<T> findAll() { return new ArrayList<>(store.values()); }
    @Override public synchronized void delete(ID id) { store.remove(id); }
}
