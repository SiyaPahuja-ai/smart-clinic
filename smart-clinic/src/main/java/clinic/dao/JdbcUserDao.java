package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Role;
import clinic.model.User;
import java.util.List;
import java.util.Optional;

public class JdbcUserDao implements UserDao {
    private static User map(java.sql.ResultSet rs) throws java.sql.SQLException {
        User u = new User(rs.getInt("user_id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("salt"), Role.valueOf(rs.getString("role")));
        int d = rs.getInt("doctor_id"); u.setDoctorId(rs.wasNull() ? null : d);
        u.setMustChange(rs.getInt("must_change") == 1);
        return u;
    }
    @Override public Optional<User> findByUsername(String name) throws DataAccessException {
        return Db.query("SELECT * FROM users WHERE username=?", ps -> ps.setString(1, name), JdbcUserDao::map).stream().findFirst();
    }
    @Override public List<User> findAll() throws DataAccessException {
        return Db.query("SELECT * FROM users ORDER BY user_id", null, JdbcUserDao::map);
    }
    @Override public void save(User u) throws DataAccessException {
        try {
            if (u.getId() == 0) {
                u.setId(Db.insert("INSERT INTO users(username,password_hash,salt,role,doctor_id,must_change) VALUES(?,?,?,?,?,?)", ps -> {
                    ps.setString(1, u.getUsername()); ps.setString(2, u.getPasswordHash()); ps.setString(3, u.getSalt());
                    ps.setString(4, u.getRole().name()); Db.setInt(ps, 5, u.getDoctorId()); ps.setInt(6, u.isMustChange() ? 1 : 0);
                }));
            } else {
                Db.update("UPDATE users SET password_hash=?,salt=?,doctor_id=?,must_change=? WHERE user_id=?", ps -> {
                    ps.setString(1, u.getPasswordHash()); ps.setString(2, u.getSalt()); Db.setInt(ps, 3, u.getDoctorId());
                    ps.setInt(4, u.isMustChange() ? 1 : 0); ps.setInt(5, u.getId());
                });
            }
        } catch (DataAccessException e) {
            throw e.isConstraintViolation() ? new DataAccessException("Username already exists", e) : e;
        }
    }
    @Override public void audit(String username, String action, String entity, int id) throws DataAccessException {
        Db.update("INSERT INTO audit_log(username,action,entity,entity_id) VALUES(?,?,?,?)", ps -> {
            ps.setString(1, username); ps.setString(2, action); ps.setString(3, entity); ps.setInt(4, id);
        });
    }
}
