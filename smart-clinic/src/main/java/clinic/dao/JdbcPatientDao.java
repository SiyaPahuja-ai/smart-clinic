package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Gender;
import clinic.model.Patient;
import java.util.List;
import java.util.Optional;

public class JdbcPatientDao implements PatientDao {
    private static final String INSERT = "INSERT INTO patients(full_name,age,gender,phone,address,blood_group,registered_on) VALUES(?,?,?,?,?,?,?)";
    private static final String UPDATE = "UPDATE patients SET full_name=?,age=?,gender=?,phone=?,address=?,blood_group=?,registered_on=? WHERE patient_id=?";

    @Override public void save(Patient p) throws DataAccessException {
        try {
            if (p.getId() == 0) p.setId(Db.insert(INSERT, ps -> bind(ps, p)));
            else Db.update(UPDATE, ps -> { bind(ps, p); ps.setInt(8, p.getId()); });
        } catch (DataAccessException e) {
            throw e.isConstraintViolation() ? new DataAccessException("Phone already registered", e) : e;
        }
    }
    private static void bind(java.sql.PreparedStatement ps, Patient p) throws java.sql.SQLException {
        ps.setString(1, p.getName()); ps.setInt(2, p.getAge()); ps.setString(3, p.getGender().name());
        ps.setString(4, p.getPhone()); ps.setString(5, p.getAddress()); ps.setString(6, p.getBloodGroup());
        Db.setDate(ps, 7, p.getRegisteredOn());
    }
    private static Patient map(java.sql.ResultSet rs) throws java.sql.SQLException {
        Patient p = new Patient(rs.getInt("patient_id"), rs.getString("full_name"), rs.getInt("age"), rs.getString("phone"));
        Gender g = Gender.parse(rs.getString("gender")); p.setGender(g == null ? Gender.O : g);
        p.setAddress(rs.getString("address")); p.setBloodGroup(rs.getString("blood_group"));
        p.setRegisteredOn(Db.date(rs, "registered_on"));
        return p;
    }
    @Override public Optional<Patient> findById(Integer id) throws DataAccessException {
        return Db.query("SELECT * FROM patients WHERE patient_id=?", ps -> ps.setInt(1, id), JdbcPatientDao::map).stream().findFirst();
    }
    @Override public Optional<Patient> findByPhone(String phone) throws DataAccessException {
        return Db.query("SELECT * FROM patients WHERE phone=?", ps -> ps.setString(1, phone), JdbcPatientDao::map).stream().findFirst();
    }
    @Override public List<Patient> findAll() throws DataAccessException {
        return Db.query("SELECT * FROM patients ORDER BY full_name", null, JdbcPatientDao::map);
    }
    @Override public void delete(Integer id) throws DataAccessException {
        Db.update("DELETE FROM patients WHERE patient_id=?", ps -> ps.setInt(1, id));
    }
}
