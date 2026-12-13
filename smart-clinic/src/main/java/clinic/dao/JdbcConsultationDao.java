package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Visit;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class JdbcConsultationDao implements ConsultationDao {
    private static final String SELECT =
        "SELECT c.appt_id, a.patient_id, a.doctor_id, a.visit_date, c.diagnosis, c.prescription, c.notes, "
        + "c.follow_up_date, c.fee_charged, c.completed_at FROM consultations c JOIN appointments a ON a.appt_id=c.appt_id ";

    @Override public void complete(int apptId, LocalDateTime end, Visit v) throws DataAccessException {
        try {
            Db.transaction(c -> {
                try (PreparedStatement ins = c.prepareStatement(
                         "INSERT INTO consultations(appt_id,diagnosis,prescription,notes,follow_up_date,fee_charged,completed_at) VALUES(?,?,?,?,?,?,?)");
                     PreparedStatement upd = c.prepareStatement(
                         "UPDATE appointments SET status='COMPLETED', end_time=? WHERE appt_id=? AND status='IN_CONSULTATION'")) {
                    ins.setInt(1, apptId); ins.setString(2, v.getDiagnosis()); ins.setString(3, v.getPrescription());
                    ins.setString(4, v.getNotes()); Db.setDate(ins, 5, v.getFollowUpDate());
                    ins.setDouble(6, v.getFeeCharged()); Db.setTs(ins, 7, end);
                    ins.executeUpdate();
                    Db.setTs(upd, 1, end); upd.setInt(2, apptId);
                    if (upd.executeUpdate() != 1) throw new SQLException("Not in consultation");   // -> rollback
                }
            });
            v.setCompletedAt(end);
        } catch (DataAccessException e) {
            throw new DataAccessException("Complete failed: " + e.getMessage(), e);
        }
    }
    private static Visit map(java.sql.ResultSet rs) throws SQLException {
        Visit v = new Visit(rs.getInt("appt_id"), rs.getInt("patient_id"), rs.getInt("doctor_id"), Db.date(rs, "visit_date"),
                rs.getString("diagnosis"), rs.getString("prescription"), rs.getString("notes"), Db.date(rs, "follow_up_date"));
        v.setFeeCharged(rs.getDouble("fee_charged")); v.setCompletedAt(Db.ts(rs, "completed_at"));
        return v;
    }
    @Override public List<Visit> findByPatient(int pid) throws DataAccessException {
        return Db.query(SELECT + "WHERE a.patient_id=? ORDER BY c.completed_at DESC", ps -> ps.setInt(1, pid), JdbcConsultationDao::map);
    }
    @Override public List<Visit> findByDate(LocalDate d) throws DataAccessException {
        return Db.query(SELECT + "WHERE a.visit_date=?", ps -> Db.setDate(ps, 1, d), JdbcConsultationDao::map);
    }
    @Override public List<Visit> findFollowUps(LocalDate d) throws DataAccessException {
        return Db.query(SELECT + "WHERE c.follow_up_date=?", ps -> Db.setDate(ps, 1, d), JdbcConsultationDao::map);
    }
}
