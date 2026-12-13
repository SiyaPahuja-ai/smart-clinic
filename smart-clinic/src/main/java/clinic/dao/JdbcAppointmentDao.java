package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Priority;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcAppointmentDao implements AppointmentDao {
    private static final String INSERT =
        "INSERT INTO appointments(patient_id,doctor_id,visit_date,slot_start,status,priority,token_no,checkin_time,start_time,end_time,reason)"
        + " VALUES(?,?,?,?,?,?,?,?,?,?,?)";
    private static final String UPDATE =
        "UPDATE appointments SET slot_start=?,visit_date=?,status=?,priority=?,token_no=?,checkin_time=?,start_time=?,end_time=?,reason=? WHERE appt_id=?";

    @Override public void save(Appointment a) throws DataAccessException {
        try {
            a.setId(Db.insert(INSERT, ps -> {
                ps.setInt(1, a.getPatientId()); ps.setInt(2, a.getDoctorId());
                Db.setDate(ps, 3, a.getVisitDate()); Db.setTs(ps, 4, a.getSlotStart());
                ps.setString(5, a.getStatus().name()); ps.setInt(6, a.getPriority().rank());
                Db.setInt(ps, 7, a.getTokenNo());
                Db.setTs(ps, 8, a.getCheckInTime()); Db.setTs(ps, 9, a.getStartTime()); Db.setTs(ps, 10, a.getEndTime());
                ps.setString(11, a.getReason());
            }));
        } catch (DataAccessException e) {            // UNIQUE(doctor_id, slot_start) / UNIQUE token
            throw e.isConstraintViolation() ? new DataAccessException("Slot already taken", e) : e;
        }
    }
    @Override public void update(Appointment a) throws DataAccessException {
        try {
            Db.update(UPDATE, ps -> {
                Db.setTs(ps, 1, a.getSlotStart()); Db.setDate(ps, 2, a.getVisitDate());
                ps.setString(3, a.getStatus().name()); ps.setInt(4, a.getPriority().rank());
                Db.setInt(ps, 5, a.getTokenNo());
                Db.setTs(ps, 6, a.getCheckInTime()); Db.setTs(ps, 7, a.getStartTime()); Db.setTs(ps, 8, a.getEndTime());
                ps.setString(9, a.getReason()); ps.setInt(10, a.getId());
            });
        } catch (DataAccessException e) {
            throw e.isConstraintViolation() ? new DataAccessException("Slot or token already taken", e) : e;
        }
    }
    /** Reschedule = one guarded UPDATE inside a transaction. */
    @Override public void reschedule(int apptId, LocalDateTime newSlot) throws DataAccessException {
        try {
            Db.transaction(c -> {
                try (PreparedStatement upd = c.prepareStatement(
                        "UPDATE appointments SET slot_start=?, visit_date=?, status='SCHEDULED' WHERE appt_id=? AND status='SCHEDULED'")) {
                    Db.setTs(upd, 1, newSlot); Db.setDate(upd, 2, newSlot.toLocalDate()); upd.setInt(3, apptId);
                    if (upd.executeUpdate() != 1) throw new SQLException("Not reschedulable");
                }
            });
        } catch (DataAccessException e) {
            throw e.isConstraintViolation() ? new DataAccessException("Slot already taken", e) : e;
        }
    }
    static Appointment map(ResultSet rs) throws SQLException {
        Appointment a = new Appointment(rs.getInt("patient_id"), rs.getInt("doctor_id"), Db.ts(rs, "slot_start"),
                AppointmentStatus.valueOf(rs.getString("status")), Priority.fromRank(rs.getInt("priority")));
        a.setId(rs.getInt("appt_id")); a.setVisitDate(Db.date(rs, "visit_date"));
        int tok = rs.getInt("token_no"); a.setTokenNo(rs.wasNull() ? null : tok);
        a.setCheckInTime(Db.ts(rs, "checkin_time")); a.setStartTime(Db.ts(rs, "start_time")); a.setEndTime(Db.ts(rs, "end_time"));
        a.setReason(rs.getString("reason"));
        return a;
    }
    @Override public Optional<Appointment> findById(Integer id) throws DataAccessException {
        return Db.query("SELECT * FROM appointments WHERE appt_id=?", ps -> ps.setInt(1, id), JdbcAppointmentDao::map).stream().findFirst();
    }
    @Override public List<Appointment> findAll() throws DataAccessException {
        return Db.query("SELECT * FROM appointments ORDER BY appt_id", null, JdbcAppointmentDao::map);
    }
    @Override public List<Appointment> findByDate(LocalDate d) throws DataAccessException {
        return Db.query("SELECT * FROM appointments WHERE visit_date=? ORDER BY appt_id", ps -> Db.setDate(ps, 1, d), JdbcAppointmentDao::map);
    }
    @Override public void delete(Integer id) throws DataAccessException {
        Db.update("DELETE FROM appointments WHERE appt_id=?", ps -> ps.setInt(1, id));
    }
    @Override public Map<AppointmentStatus, Long> countByStatus(LocalDate d) throws DataAccessException {
        Map<AppointmentStatus, Long> out = new EnumMap<>(AppointmentStatus.class);
        Db.query("SELECT status, COUNT(*) AS n FROM appointments WHERE visit_date=? GROUP BY status",
                ps -> Db.setDate(ps, 1, d), rs -> { out.put(AppointmentStatus.valueOf(rs.getString("status")), rs.getLong("n")); return null; });
        return out;
    }
}
