package clinic.service;

import clinic.dao.AppointmentDao;
import clinic.exception.*;
import clinic.io.AppConfig;
import clinic.io.FileLogger;
import clinic.model.*;
import clinic.util.TimeUtil;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** C3: check-in, walk-in, tokens, call-next, skip. Database writes happen outside the QueueManager lock. */
public class FrontDeskService {
    private final AppointmentDao dao; private final QueueManager queue; private final TokenGenerator tokens;
    private final DoctorService doctors; private final PatientService patients; private final AuditService audit;
    private final AppConfig cfg;
    private final Object deskLock = new Object();     // serialises check-in / walk-in / skip across desks

    public FrontDeskService(AppointmentDao dao, QueueManager queue, TokenGenerator tokens, DoctorService doctors,
                            PatientService patients, AuditService audit, AppConfig cfg) {
        this.dao = dao; this.queue = queue; this.tokens = tokens; this.doctors = doctors;
        this.patients = patients; this.audit = audit; this.cfg = cfg;
    }
    public QueueManager queue() { return queue; }

    /** Restart recovery: queue and token counters are rebuilt from today's rows. */
    public void rebuild() throws ClinicException {
        List<Appointment> today = dao.findByDate(LocalDate.now());
        tokens.seedFrom(today);
        queue.rebuild(today);
    }
    private void requireOnDuty(Doctor d) throws ValidationException {
        if (!d.isActive()) throw new ValidationException("doctor", d.getName() + " is on leave");
        if (cfg.enforceShift()) {
            var t = LocalDateTime.now().toLocalTime();
            if (t.isBefore(d.getShiftStart()) || !t.isBefore(d.getShiftEnd()))
                throw new ValidationException("doctor", d.getName() + " is off-shift");
        }
    }
    /** Check-in of a booked appointment (today only). */
    public Appointment checkIn(int apptId, boolean emergency) throws ClinicException {
        synchronized (deskLock) {
            Appointment a = dao.findById(apptId).orElseThrow(() -> new ValidationException("appointment", "not found"));
            Doctor d = doctors.get(a.getDoctorId());
            requireOnDuty(d);
            if (!a.getStatus().canMoveTo(AppointmentStatus.CHECKED_IN))
                throw new ValidationException("status", "cannot check in from " + a.getStatus());
            if (!a.getVisitDate().equals(LocalDate.now())) throw new ValidationException("date", "check-in is only possible on the appointment day");
            Patient p = patients.get(a.getPatientId());
            LocalDateTime now = LocalDateTime.now();
            Priority pr = emergency ? Priority.EMERGENCY : a.getPriority();
            if (pr == Priority.APPOINTMENT && a.getSlotStart() != null
                    && now.isAfter(a.getSlotStart().plusMinutes(cfg.lateArrivalMinutes()))) pr = Priority.WALK_IN;   // late-arrival rule
            if (pr.rank() > Priority.SENIOR.rank() && p.isSenior()) pr = Priority.SENIOR;
            Priority oldPr = a.getPriority();
            a.setPriority(pr); a.setTokenNo(tokens.next(d.getId(), LocalDate.now()));
            a.setCheckInTime(now); a.transitionTo(AppointmentStatus.CHECKED_IN);
            try { dao.update(a); }
            catch (DataAccessException e) {
                a.setStatus(AppointmentStatus.SCHEDULED); a.setPriority(oldPr); a.setTokenNo(null); a.setCheckInTime(null);
                throw e;
            }
            queue.enqueue(a);
            audit.log("CHECK_IN", "appointment", a.getId());
            return a;
        }
    }
    /** Walk-in (no appointment): creates the row, issues a token and queues the patient. */
    public Appointment walkIn(int patientId, int doctorId, boolean emergency) throws ClinicException {
        synchronized (deskLock) {
            Doctor d = doctors.get(doctorId);
            requireOnDuty(d);
            Patient p = patients.get(patientId);
            if (queue.contains(patientId, doctorId)) throw new ValidationException("patient", "is already in this doctor's queue");
            Priority pr = emergency ? Priority.EMERGENCY : (p.isSenior() ? Priority.SENIOR : Priority.WALK_IN);
            LocalDateTime now = LocalDateTime.now();
            Appointment a = new Appointment(patientId, doctorId, null, AppointmentStatus.CHECKED_IN, pr);
            a.setVisitDate(LocalDate.now());
            a.setTokenNo(tokens.next(doctorId, LocalDate.now()));
            a.setCheckInTime(now);
            dao.save(a);
            queue.enqueue(a);
            audit.log("WALK_IN", "appointment", a.getId());
            return a;
        }
    }
    public Appointment callNext(int doctorId) throws ClinicException {
        doctors.get(doctorId);
        Appointment a = queue.callNext(doctorId);
        return persistStart(a);
    }
    /** Used by simulated doctor threads: blocks (WAITING) until a patient is available. */
    public Appointment awaitAndStart(int doctorId) throws InterruptedException, ClinicException {
        return persistStart(queue.awaitNext(doctorId));
    }
    private Appointment persistStart(Appointment a) throws ClinicException {
        try { dao.update(a); }
        catch (DataAccessException e) { queue.unCall(a); throw e; }
        audit.log("CALL_NEXT", "appointment", a.getId());
        return a;
    }
    /** Patient did not respond: remove from the queue and mark NO_SHOW. */
    public void skip(int apptId) throws ClinicException {
        synchronized (deskLock) {
            Appointment a = queue.remove(apptId);
            if (a == null) throw new ValidationException("appointment", "is not waiting in a queue");
            a.transitionTo(AppointmentStatus.NO_SHOW);
            dao.update(a);
            audit.log("SKIP_NO_SHOW", "appointment", apptId);
        }
    }
    /** Called every minute by ReminderThread. Persists promotions after the queue lock is released. */
    public List<Appointment> runAging() {
        List<Appointment> promoted = queue.applyAging(Duration.ofMinutes(cfg.agingMinutes()));
        for (Appointment a : promoted) {
            FileLogger.get().info("AGING promoted " + a + " to " + a.getPriority());
            try { dao.update(a); } catch (DataAccessException e) { FileLogger.get().error("aging persist failed", e); }
        }
        return promoted;
    }
    public int estimateWaitMinutes(int doctorId) { return (int) Math.round(queue.estimateWait(doctorId)); }
    public String tokenLabel(Appointment a) {
        Doctor d = doctors.find(a.getDoctorId());
        return (d == null || a.getTokenNo() == null) ? "--" : TokenGenerator.format(d, a.getTokenNo());
    }
    /** Token slip built with StringBuilder (Lecture 2). */
    public String slip(Appointment a) {
        Doctor d = doctors.find(a.getDoctorId());
        String patient;
        try { patient = patients.get(a.getPatientId()).getName(); } catch (ClinicException e) { patient = "#" + a.getPatientId(); }
        StringBuilder sb = new StringBuilder();
        sb.append("=========== TOKEN SLIP ===========\n");
        sb.append("TOKEN    : ").append(tokenLabel(a)).append('\n');
        sb.append("Patient  : ").append(patient).append('\n');
        sb.append("Doctor   : ").append(d == null ? "?" : d.getName() + " (" + d.getSpecialization() + ")").append('\n');
        sb.append("Priority : ").append(a.getPriority()).append('\n');
        sb.append("Arrival  : ").append(TimeUtil.dateTime(a.getCheckInTime())).append('\n');
        if (a.getSlotStart() != null) sb.append("Slot     : ").append(TimeUtil.dateTime(a.getSlotStart())).append('\n');
        sb.append("Est. wait: ").append(d == null ? 0 : estimateWaitMinutes(d.getId())).append(" min\n");
        if (d != null) sb.append("Fee (base): Rs ").append(String.format("%.2f", d.getFee())).append('\n');
        sb.append("==================================\n");
        return sb.toString();
    }
}
