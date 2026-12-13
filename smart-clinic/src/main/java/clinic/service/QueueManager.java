package clinic.service;

import clinic.exception.ClinicException;
import clinic.exception.QueueEmptyException;
import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Priority;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Per-doctor priority queues. All state changes happen inside synchronized blocks on this monitor;
 * listeners are notified AFTER the lock is released so the UI can never deadlock the engine.
 */
public class QueueManager {
    /** Priority first (EMERGENCY ... WALK_IN), then token number = first-come-first-served inside a class. */
    public static final Comparator<Appointment> ORDER =
        Comparator.comparingInt((Appointment a) -> a.getPriority().rank()).thenComparingInt(Appointment::tokenOrMax);

    private final Map<Integer, PriorityQueue<Appointment>> queues = new HashMap<>();
    private final Map<Integer, Appointment> serving = new HashMap<>();
    private final Map<Integer, Deque<Double>> samples = new HashMap<>();
    private final List<QueueListener> listeners = new CopyOnWriteArrayList<>();
    private final double defaultConsultMinutes;

    public QueueManager() { this(10); }
    public QueueManager(double defaultConsultMinutes) { this.defaultConsultMinutes = defaultConsultMinutes; }

    public void addListener(QueueListener l) { listeners.add(l); }
    public void removeListener(QueueListener l) { listeners.remove(l); }
    private void fire(int doctorId) {
        for (QueueListener l : listeners) {
            try { l.onQueueChanged(doctorId); } catch (RuntimeException e) { /* a broken view must not break the queue */ }
        }
    }
    private PriorityQueue<Appointment> q(int doctorId) { return queues.computeIfAbsent(doctorId, id -> new PriorityQueue<>(ORDER)); }

    /** Appointment must already be CHECKED_IN with token and priority set by FrontDeskService. */
    public void enqueue(Appointment a) {
        synchronized (this) { q(a.getDoctorId()).offer(a); notifyAll(); }
        fire(a.getDoctorId());
    }
    public Appointment callNext(int doctorId) throws ClinicException {
        Appointment next;
        synchronized (this) { next = takeLocked(doctorId); }
        fire(doctorId);
        return next;
    }
    private Appointment takeLocked(int doctorId) throws ClinicException {
        if (serving.containsKey(doctorId))
            throw new ClinicException("Finish the current consultation first (appointment #" + serving.get(doctorId).getId() + ")");
        PriorityQueue<Appointment> q = queues.get(doctorId);
        if (q == null || q.isEmpty()) throw new QueueEmptyException(doctorId);
        Appointment a = q.poll();
        a.transitionTo(AppointmentStatus.IN_CONSULTATION);
        a.setStartTime(LocalDateTime.now());
        serving.put(doctorId, a);
        return a;
    }
    /** Guarded block (Lectures 15-16): a doctor worker sleeps in wait() until there is somebody to call. */
    public Appointment awaitNext(int doctorId) throws InterruptedException {
        Appointment a;
        synchronized (this) {
            while (serving.containsKey(doctorId) || waitingCountLocked(doctorId) == 0) wait();   // re-check: spurious wake-ups
            try { a = takeLocked(doctorId); } catch (ClinicException e) { throw new IllegalStateException(e); }
        }
        fire(doctorId);
        return a;
    }
    /** Undo callNext when persisting the status failed. */
    public void unCall(Appointment a) {
        synchronized (this) {
            serving.remove(a.getDoctorId());
            a.setStatus(AppointmentStatus.CHECKED_IN); a.setStartTime(null);
            q(a.getDoctorId()).offer(a);
            notifyAll();
        }
        fire(a.getDoctorId());
    }
    /** Consultation over: free the doctor and remember how long it took (rolling average). */
    public void finish(int doctorId, double minutes) {
        synchronized (this) {
            serving.remove(doctorId);
            Deque<Double> d = samples.computeIfAbsent(doctorId, k -> new ArrayDeque<>());
            d.addLast(minutes); if (d.size() > 10) d.removeFirst();
            notifyAll();
        }
        fire(doctorId);
    }
    public Appointment remove(int apptId) {
        Appointment found = null;
        synchronized (this) {
            for (PriorityQueue<Appointment> q : queues.values()) {
                Iterator<Appointment> it = q.iterator();
                while (it.hasNext()) { Appointment a = it.next(); if (a.getId() == apptId) { it.remove(); found = a; break; } }
                if (found != null) break;
            }
        }
        if (found != null) fire(found.getDoctorId());
        return found;
    }
    /**
     * Promotes patients who waited longer than {@code limit} by one level (WALK_IN -> APPOINTMENT -> SENIOR).
     * EMERGENCY is reserved for staff triage, so aging stops at SENIOR. A PriorityQueue does not re-sort in place,
     * so promoted items are removed and re-inserted.
     */
    public List<Appointment> applyAging(Duration limit) {
        List<Appointment> all = new ArrayList<>();
        Set<Integer> touched = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        synchronized (this) {
            for (Map.Entry<Integer, PriorityQueue<Appointment>> e : queues.entrySet()) {
                List<Appointment> promoted = new ArrayList<>();
                Iterator<Appointment> it = e.getValue().iterator();
                while (it.hasNext()) {
                    Appointment a = it.next();
                    if (a.getPriority().rank() > Priority.SENIOR.rank()
                            && a.getAgedAt() != null && Duration.between(a.getAgedAt(), now).compareTo(limit) > 0) {
                        it.remove();
                        a.setPriority(a.getPriority().promote()); a.setAgedAt(now); a.addPromotion();
                        promoted.add(a);
                    }
                }
                if (!promoted.isEmpty()) { e.getValue().addAll(promoted); all.addAll(promoted); touched.add(e.getKey()); }
            }
        }
        touched.forEach(this::fire);
        return all;
    }
    /** Restart recovery from today's rows. */
    public void rebuild(List<Appointment> today) {
        Set<Integer> docs = new HashSet<>();
        synchronized (this) {
            queues.clear(); serving.clear();
            for (Appointment a : today) {
                if (a.getStatus() == AppointmentStatus.CHECKED_IN) q(a.getDoctorId()).offer(a);
                else if (a.getStatus() == AppointmentStatus.IN_CONSULTATION) serving.put(a.getDoctorId(), a);
                else continue;
                docs.add(a.getDoctorId());
            }
            notifyAll();
        }
        docs.forEach(this::fire);
    }
    // ---------- read-only views (copies) ----------
    private int waitingCountLocked(int doctorId) { PriorityQueue<Appointment> q = queues.get(doctorId); return q == null ? 0 : q.size(); }
    public synchronized int waitingCount(int doctorId) { return waitingCountLocked(doctorId); }
    public synchronized int totalWaiting() { int n = 0; for (PriorityQueue<Appointment> q : queues.values()) n += q.size(); return n; }
    public synchronized List<Appointment> snapshot(int doctorId) {
        PriorityQueue<Appointment> q = queues.get(doctorId);
        List<Appointment> out = q == null ? new ArrayList<>() : new ArrayList<>(q);
        out.sort(ORDER);
        return out;
    }
    public synchronized Appointment servingFor(int doctorId) { return serving.get(doctorId); }
    public synchronized Appointment findServing(int apptId) {
        for (Appointment a : serving.values()) if (a.getId() == apptId) return a;
        return null;
    }
    public synchronized boolean contains(int patientId, int doctorId) {
        Appointment s = serving.get(doctorId);
        if (s != null && s.getPatientId() == patientId) return true;
        PriorityQueue<Appointment> q = queues.get(doctorId);
        if (q != null) for (Appointment a : q) if (a.getPatientId() == patientId) return true;
        return false;
    }
    public synchronized double avgConsultMinutes(int doctorId) {
        Deque<Double> d = samples.get(doctorId);
        if (d == null || d.isEmpty()) return defaultConsultMinutes;
        return d.stream().mapToDouble(Double::doubleValue).average().orElse(defaultConsultMinutes);
    }
    /** (people ahead) x (rolling average consultation minutes of that doctor). */
    public synchronized double estimateWait(int doctorId) { return waitingCountLocked(doctorId) * avgConsultMinutes(doctorId); }
}
