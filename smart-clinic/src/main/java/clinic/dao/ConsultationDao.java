package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Visit;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ConsultationDao {
    /** One transaction: insert the consultation AND mark the appointment COMPLETED (only if IN_CONSULTATION). */
    void complete(int apptId, LocalDateTime endTime, Visit v) throws DataAccessException;
    List<Visit> findByPatient(int patientId) throws DataAccessException;   // newest first
    List<Visit> findByDate(LocalDate visitDate) throws DataAccessException;
    List<Visit> findFollowUps(LocalDate day) throws DataAccessException;
}
