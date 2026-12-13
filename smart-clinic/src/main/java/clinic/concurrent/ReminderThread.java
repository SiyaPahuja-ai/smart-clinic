package clinic.concurrent;

import clinic.exception.ClinicException;
import clinic.io.FileLogger;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Visit;
import clinic.service.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Daemon: every minute posts upcoming-appointment reminders, runs aging and raises long-wait alerts. */
public class ReminderThread extends Thread {
    private final SchedulerService scheduler; private final FrontDeskService desk; private final ConsultationService consultations;
    private final PatientService patients; private final DoctorService doctors; private final NotificationCenter notes;
    private final long intervalMs; private final int agingMinutes;
    private final Set<String> posted = new HashSet<>();
    private volatile boolean running = true;

    public ReminderThread(SchedulerService s, FrontDeskService d, ConsultationService c, PatientService p, DoctorService docs,
                          NotificationCenter n, long intervalMs, int agingMinutes) {
        scheduler = s; desk = d; consultations = c; patients = p; doctors = docs; notes = n;
        this.intervalMs = intervalMs; this.agingMinutes = agingMinutes;
        setDaemon(true); setName("reminder");                 // daemon: dies with the JVM
    }
    public void shutdown() { running = false; interrupt(); }

    @Override public void run() {
        while (running) {
            try {
                tick();
                Thread.sleep(intervalMs);                      // TIMED_WAITING
            } catch (InterruptedException e) { break; }
            catch (RuntimeException | ClinicException e) { FileLogger.get().error("reminder tick failed", e); }
        }
    }
    /** One scan; public so tests can call it directly. */
    public void tick() throws ClinicException {
        LocalDateTime now = LocalDateTime.now();
        for (Appointment a : scheduler.forDate(LocalDate.now())) {
            if (a.getStatus() == AppointmentStatus.SCHEDULED && a.getSlotStart() != null && a.getSlotStart().isAfter(now)
                    && Duration.between(now, a.getSlotStart()).toMinutes() <= 30 && posted.add("R" + a.getId())) {
                notes.add("Reminder: " + name(a.getPatientId()) + " has an appointment at " + a.getSlotStart().toLocalTime());
            }
        }
        desk.runAging().forEach(a -> notes.add("Aging: " + name(a.getPatientId()) + " promoted to " + a.getPriority()));
        for (var d : doctors.active())
            for (Appointment a : desk.queue().snapshot(d.getId()))
                if (a.getCheckInTime() != null && Duration.between(a.getCheckInTime(), now).toMinutes() >= agingMinutes && posted.add("W" + a.getId()))
                    notes.add("Wait alert: " + name(a.getPatientId()) + " has waited over " + agingMinutes + " min for " + d.getName());
        for (Visit v : consultations.followUpsOn(LocalDate.now()))
            if (posted.add("F" + v.getAppointmentId())) notes.add("Follow-up due today: " + name(v.getPatientId()));
    }
    private String name(int patientId) {
        try { return patients.get(patientId).getName(); } catch (ClinicException e) { return "#" + patientId; }
    }
}
