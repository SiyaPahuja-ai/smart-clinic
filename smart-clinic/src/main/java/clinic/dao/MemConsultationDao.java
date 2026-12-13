package clinic.dao;

import clinic.exception.DataAccessException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Visit;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class MemConsultationDao implements ConsultationDao {
    private final MemAppointmentDao appts;
    private final List<Visit> visits = new ArrayList<>();
    private final Map<Integer, LocalDate> visitDates = new HashMap<>();
    public MemConsultationDao(MemAppointmentDao appts) { this.appts = appts; }

    /** Validates only; the service mutates the shared Appointment object afterwards. */
    @Override public synchronized void complete(int apptId, LocalDateTime end, Visit v) throws DataAccessException {
        Appointment a = appts.findById(apptId).orElseThrow(() -> new DataAccessException("No such appointment"));
        if (a.getStatus() != AppointmentStatus.IN_CONSULTATION) throw new DataAccessException("Not in consultation");
        for (Visit o : visits) if (o.getAppointmentId() == apptId) throw DataAccessException.duplicate("Already completed");
        v.setCompletedAt(end);
        visits.add(v);
        visitDates.put(apptId, a.getVisitDate());
    }
    @Override public synchronized List<Visit> findByPatient(int pid) {
        return visits.stream().filter(v -> v.getPatientId() == pid)
                .sorted(Comparator.comparing(Visit::getCompletedAt).reversed()).collect(Collectors.toList());
    }
    @Override public synchronized List<Visit> findByDate(LocalDate d) {
        return visits.stream().filter(v -> d.equals(visitDates.get(v.getAppointmentId()))).collect(Collectors.toList());
    }
    @Override public synchronized List<Visit> findFollowUps(LocalDate d) {
        return visits.stream().filter(v -> d.equals(v.getFollowUpDate())).collect(Collectors.toList());
    }
}
