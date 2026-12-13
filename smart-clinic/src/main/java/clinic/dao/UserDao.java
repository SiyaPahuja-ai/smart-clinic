package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.User;
import java.util.List;
import java.util.Optional;

public interface UserDao {
    Optional<User> findByUsername(String username) throws DataAccessException;
    List<User> findAll() throws DataAccessException;
    void save(User u) throws DataAccessException;       // insert when id==0, else update
    void audit(String username, String action, String entity, int entityId) throws DataAccessException;
}
