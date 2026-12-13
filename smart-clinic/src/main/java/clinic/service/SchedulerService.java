package clinic.service;

import clinic.dao.AppointmentDao;
import clinic.exception.*;
import clinic.io.FileLogger;
import clinic.model.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/** C2: book / reschedule / cancel with conflict detection. gridLock guards the shared slot grids. */
public class SchedulerService {
    private final AppointmentDao dao; private final DoctorService doctors; private final PatientService patients;
    private final AuditService audit;
    private final Object gridLock = new Object();
    private final Map<LocalDate, SlotGrid> grids = new HashMap<>();
    private int gridVersion = -1;

    public SchedulerService(AppointmentDao dao, DoctorService doctors, PatientService patients, AuditService audit) {
        this.dao = dao; this.doctors = doctors; this.patients = patients; this.audit = audit;
    }
    /** Grid cache: rebuilt from the database when a date is first needed or the doctor list changed. */
    public SlotGrid gridFor(LocalDate day) throws ClinicException {
        synchronized (gridLock) {
            if (gridVersion != doctors.version()) { grids.clear(); gridVersion = doctors.version(); }
            SlotGrid g = grids.get(day);
            if (g == null) { g = new SlotGrid(doctors.all(), day, dao.findByDate(day)); grids.put(day, g); }
            return g;
        }
    }
    public void invalidate() { synchronized (gridLock) { grids.clear(); } }

    public Appointment book(int patientId, int doctorId, LocalDateTime slot, Priority requested, String reason) throws ClinicException {
        Doctor d = doctors.get(doctorId);
        if (!d.isActive()) throw new ValidationException("doctor", "is on leave - no new bookings");
        if (slot.isBefore(LocalDateTime.now())) throw new ValidationException("slot", "in the past");
        if (d.slotIndex(slot) < 0) throw new ValidationException("slot", "outside doctor shift ("
                + d.getShiftStart() + "-" + d.getShiftEnd() + ", every " + d.getSlotMinutes() + " min)");
        Patient p = patients.get(patientId);
        Priority pr = requested != null ? requested : (p.isSenior() ? Priority.SENIOR : Priority.APPOINTMENT);
        synchronized (gridLock) {
            SlotGrid grid = gridFor(slot.toLocalDate());
            if (!grid.isFree(doctorId, slot)) throw new SlotUnavailableException(d, slot, nextFree(d, slot, 3));
            for (Appointment o : dao.findByDate(slot.toLocalDate()))
                if (o.getPatientId() == patientId && SlotGrid.occupies(o) && slot.equals(o.getSlotStart()))
                    throw new ValidationException("slot", "patient already has an appointment at this time");
            Appointment a = new Appointment(patientId, doctorId, slot, AppointmentStatus.SCHEDULED, pr);
            a.setReason(reason);
            try { dao.save(a); }                                 // UNIQUE(doctor_id, slot_start) = last line of defence
            catch (DataAccessException e) {
                if (e.isConstraintViolation()) { grid.mark(doctorId, slot); throw new SlotUnavailableException(d, slot, nextFree(d, slot, 3)); }
                throw e;
            }
            grid.mark(doctorId, slot);
            audit.log("APPT_BOOK", "appointment", a.getId());
            return a;
        }
    }
    public void reschedule(int apptId, LocalDateTime newSlot) throws ClinicException {
        synchronized (gridLock) {
            Appointment a = dao.findById(apptId).orElseThrow(() -> new ValidationException("appointment", "not found"));
            if (!a.getStatus().canMoveTo(AppointmentStatus.RESCHEDULED))
                throw new ValidationException("status", "only SCHEDULED appointments can be rescheduled (is " + a.getStatus() + ")");
            Doctor d = doctors.get(a.getDoctorId());
            if (newSlot.isBefore(LocalDateTime.now())) throw new ValidationException("slot", "in the past");
            if (d.slotIndex(newSlot) < 0) throw new ValidationException("slot", "outside doctor shift");
            SlotGrid newGrid = gridFor(newSlot.toLocalDate());
            if (!newGrid.isFree(d.getId(), newSlot)) throw new SlotUnavailableException(d, newSlot, nextFree(d, newSlot, 3));
            LocalDateTime old = a.getSlotStart();
            try { dao.reschedule(apptId, newSlot); }              // transaction: rolls back when the new slot is taken
            catch (DataAccessException e) {
                if (e.isConstraintViolation()) throw new SlotUnavailableException(d, newSlot, nextFree(d, newSlot, 3));
                throw e;
            }
            if (old != null) gridFor(old.toLocalDate()).release(d.getId(), old);
            newGrid.mark(d.getId(), newSlot);
            a.setSlotStart(newSlot); a.setVisitDate(newSlot.toLocalDate());
            audit.log("APPT_RESCHEDULED", "appointment", apptId);
        }
    }
    /** Allowed only from SCHEDULED. The slot is released (slot_start set to NULL so the UNIQUE key frees it). */
    public void cancel(int apptId) throws ClinicException {
        synchronized (gridLock) {
            Appointment a = dao.findById(apptId).orElseThrow(() -> new ValidationException("appointment", "not found"));
            if (!a.getStatus().canMoveTo(AppointmentStatus.CANCELLED))
                throw new ValidationException("status", "only SCHEDULED appointments can be cancelled (is " + a.getStatus() + ")");
            LocalDateTime old = a.getSlotStart();
            boolean late = old != null && Duration.between(LocalDateTime.now(), old).toMinutes() < 30;
            a.setStatus(AppointmentStatus.CANCELLED); a.setSlotStart(null);
            try { dao.update(a); }
            catch (DataAccessException e) { a.setStatus(AppointmentStatus.SCHEDULED); a.setSlotStart(old); throw e; }
            if (old != null) gridFor(old.toLocalDate()).release(a.getDoctorId(), old);
            if (late) FileLogger.get().warn("LATE-CANCEL appointment " + apptId);
            audit.log(late ? "APPT_LATE_CANCEL" : "APPT_CANCEL", "appointment", apptId);
        }
    }
    public void markNoShow(int apptId) throws ClinicException {
        synchronized (gridLock) {
            Appointment a = dao.findById(apptId).orElseThrow(() -> new ValidationException("appointment", "not found"));
            if (!a.getStatus().canMoveTo(AppointmentStatus.NO_SHOW))
                throw new ValidationException("status", "cannot mark no-show from " + a.getStatus());
            a.setStatus(AppointmentStatus.NO_SHOW);
            dao.update(a);
            audit.log("APPT_NO_SHOW", "appointment", apptId);
        }
    }
    /** Nearest free slots: TreeSet.ceiling/higher walk forward from the requested time, then backwards. */
    public List<LocalDateTime> nextFree(Doctor d, LocalDateTime requested, int n) throws ClinicException {
        SlotGrid g = gridFor(requested.toLocalDate());
        TreeSet<LocalTime> free = new TreeSet<>();
        LocalDateTime now = LocalDateTime.now();
        for (int c = 0; c < d.slotCount(); c++) {
            LocalTime t = d.slotTime(c);
            if (g.isFree(d.getId(), requested.toLocalDate().atTime(t)) && requested.toLocalDate().atTime(t).isAfter(now)) free.add(t);
        }
        List<LocalDateTime> out = new ArrayList<>();
        LocalTime t = free.ceiling(requested.toLocalTime());
        while (t != null && out.size() < n) { out.add(requested.toLocalDate().atTime(t)); t = free.higher(t); }
        t = free.lower(requested.toLocalTime());
        while (t != null && out.size() < n) { out.add(requested.toLocalDate().atTime(t)); t = free.lower(t); }
        return out;
    }
    /** Booked slots of one doctor on one day, sorted by time (TreeMap). */
    public TreeMap<LocalTime, Appointment> daySchedule(int doctorId, LocalDate day) throws ClinicException {
        TreeMap<LocalTime, Appointment> m = new TreeMap<>();
        for (Appointment a : dao.findByDate(day))
            if (a.getDoctorId() == doctorId && SlotGrid.occupies(a)) m.put(a.getSlotStart().toLocalTime(), a);
        return m;
    }
    public List<Appointment> forDate(LocalDate day) throws ClinicException {
        List<Appointment> l = new ArrayList<>(dao.findByDate(day));
        l.sort(Comparator.comparing((Appointment a) -> a.getSlotStart() == null ? LocalDateTime.MAX : a.getSlotStart()));
        return l;
    }
}
