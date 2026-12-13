package clinic.dao;

import clinic.model.User;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class MemUserDao implements UserDao {
    private final Map<String, User> users = new LinkedHashMap<>();
    private final AtomicInteger seq = new AtomicInteger();
    private final List<String> auditRows = new CopyOnWriteArrayList<>();
    @Override public synchronized Optional<User> findByUsername(String u) { return Optional.ofNullable(users.get(u)); }
    @Override public synchronized List<User> findAll() { return new ArrayList<>(users.values()); }
    @Override public synchronized void save(User u) throws clinic.exception.DataAccessException {
        if (u.getId() == 0) {
            if (users.containsKey(u.getUsername())) throw clinic.exception.DataAccessException.duplicate("Username already exists");
            u.setId(seq.incrementAndGet());
        }
        users.put(u.getUsername(), u);
    }
    @Override public void audit(String user, String action, String entity, int id) { auditRows.add(user + "|" + action + "|" + entity + "|" + id); }
    public List<String> auditRows() { return auditRows; }
}
