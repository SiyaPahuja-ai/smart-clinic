package clinic.dao;

import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.repository.InMemoryRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class MemAppointmentDao extends InMemoryRepository<Appointment, Integer> implements AppointmentDao {
    private final AtomicInteger seq = new AtomicInteger();

    private void checkUnique(Appointment a) throws DataAccessException {
        for (Appointment o : store.values()) {
            if (o == a || o.getId().intValue() == a.getId().intValue() && a.getId() != 0) continue;
            if (a.getSlotStart() != null && a.getSlotStart().equals(o.getSlotStart()) && o.getDoctorId() == a.getDoctorId())
                throw DataAccessException.duplicate("Slot already taken");
            if (a.getTokenNo() != null && a.getTokenNo().equals(o.getTokenNo()) && o.getDoctorId() == a.getDoctorId()
                    && o.getVisitDate().equals(a.getVisitDate()))
                throw DataAccessException.duplicate("Token already issued");
        }
    }
    @Override public synchronized void save(Appointment a) throws ClinicException {
        checkUnique(a);
        if (a.getId() == 0) a.setId(seq.incrementAndGet());
        store.put(a.getId(), a);
    }
    @Override public synchronized void update(Appointment a) throws DataAccessException {
        if (!store.containsKey(a.getId())) throw new DataAccessException("No such appointment " + a.getId());
        checkUnique(a);
        store.put(a.getId(), a);
    }
    @Override public synchronized List<Appointment> findByDate(LocalDate d) {
        return store.values().stream().filter(a -> a.getVisitDate().equals(d)).collect(Collectors.toList());
    }
    @Override public synchronized void reschedule(int id, LocalDateTime newSlot) throws DataAccessException {
        Appointment a = store.get(id);
        if (a == null || a.getStatus() != AppointmentStatus.SCHEDULED) throw new DataAccessException("Not reschedulable");
        for (Appointment o : store.values())
            if (o != a && o.getDoctorId() == a.getDoctorId() && newSlot.equals(o.getSlotStart()))
                throw DataAccessException.duplicate("Slot already taken");
        a.setSlotStart(newSlot); a.setVisitDate(newSlot.toLocalDate());
    }
    @Override public synchronized Map<AppointmentStatus, Long> countByStatus(LocalDate d) {
        return findByDate(d).stream().collect(Collectors.groupingBy(Appointment::getStatus,
                () -> new EnumMap<>(AppointmentStatus.class), Collectors.counting()));
    }
}
