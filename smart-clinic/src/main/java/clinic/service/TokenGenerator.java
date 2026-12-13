package clinic.service;

import clinic.model.Appointment;
import clinic.model.Doctor;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Daily per-doctor token numbers. synchronized = the critical section of Lectures 13-14. */
public final class TokenGenerator {
    private final Map<String, Integer> seq = new HashMap<>();   // key = doctorId|date
    private static String key(int doctorId, LocalDate day) { return doctorId + "|" + day; }

    public synchronized int next(int doctorId, LocalDate day) { return seq.merge(key(doctorId, day), 1, Integer::sum); }
    public synchronized void seed(int doctorId, LocalDate day, int lastUsed) { seq.merge(key(doctorId, day), lastUsed, Math::max); }
    /** Restart recovery: continue after the highest token already stored. */
    public synchronized void seedFrom(List<Appointment> rows) {
        for (Appointment a : rows) if (a.getTokenNo() != null) seed(a.getDoctorId(), a.getVisitDate(), a.getTokenNo());
    }
    public static String format(Doctor d, int n) { return String.format("%s-%03d", d.getCode(), n); }
}
