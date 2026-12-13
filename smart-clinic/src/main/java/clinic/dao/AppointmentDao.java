package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.repository.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AppointmentDao extends Repository<Appointment, Integer> {
    List<Appointment> findByDate(LocalDate d) throws DataAccessException;
    /** Persist every mutable field of an existing appointment. */
    void update(Appointment a) throws DataAccessException;
    /** Atomic move of a SCHEDULED appointment to a new slot (transaction). */
    void reschedule(int apptId, LocalDateTime newSlot) throws DataAccessException;
    /** SQL aggregate (GROUP BY) used next to the stream version in ReportService. */
    Map<AppointmentStatus, Long> countByStatus(LocalDate d) throws DataAccessException;
}
