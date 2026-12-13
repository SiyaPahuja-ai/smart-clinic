package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Doctor;
import java.sql.Time;
import java.util.List;
import java.util.Optional;

public class JdbcDoctorDao implements DoctorDao {
    private static final String INSERT = "INSERT INTO doctors(full_name,code,specialization,fee,shift_start,shift_end,slot_minutes,active) VALUES(?,?,?,?,?,?,?,?)";
    private static final String UPDATE = "UPDATE doctors SET full_name=?,code=?,specialization=?,fee=?,shift_start=?,shift_end=?,slot_minutes=?,active=? WHERE doctor_id=?";

    @Override public void save(Doctor d) throws DataAccessException {
        try {
            if (d.getId() == 0) d.setId(Db.insert(INSERT, ps -> bind(ps, d)));
            else Db.update(UPDATE, ps -> { bind(ps, d); ps.setInt(9, d.getId()); });
        } catch (DataAccessException e) {
            throw e.isConstraintViolation() ? new DataAccessException("Doctor code already used", e) : e;
        }
    }
    private static void bind(java.sql.PreparedStatement ps, Doctor d) throws java.sql.SQLException {
        ps.setString(1, d.getName()); ps.setString(2, d.getCode()); ps.setString(3, d.getSpecialization());
        ps.setDouble(4, d.getFee()); ps.setTime(5, Time.valueOf(d.getShiftStart())); ps.setTime(6, Time.valueOf(d.getShiftEnd()));
        ps.setInt(7, d.getSlotMinutes()); ps.setInt(8, d.isActive() ? 1 : 0);
    }
    private static Doctor map(java.sql.ResultSet rs) throws java.sql.SQLException {
        Doctor d = new Doctor(rs.getInt("doctor_id"), rs.getString("full_name"), rs.getString("code"),
                rs.getString("specialization"), rs.getDouble("fee"), rs.getTime("shift_start").toLocalTime(),
                rs.getTime("shift_end").toLocalTime(), rs.getInt("slot_minutes"));
        d.setActive(rs.getInt("active") == 1);
        return d;
    }
    @Override public Optional<Doctor> findById(Integer id) throws DataAccessException {
        return Db.query("SELECT * FROM doctors WHERE doctor_id=?", ps -> ps.setInt(1, id), JdbcDoctorDao::map).stream().findFirst();
    }
    @Override public List<Doctor> findAll() throws DataAccessException {
        return Db.query("SELECT * FROM doctors ORDER BY doctor_id", null, JdbcDoctorDao::map);
    }
    @Override public void delete(Integer id) throws DataAccessException {
        Db.update("DELETE FROM doctors WHERE doctor_id=?", ps -> ps.setInt(1, id));
    }
}
