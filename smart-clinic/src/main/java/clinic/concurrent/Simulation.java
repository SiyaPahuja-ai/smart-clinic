package clinic.concurrent;

import clinic.exception.ClinicException;
import clinic.io.FileLogger;
import clinic.model.Appointment;
import clinic.model.Doctor;
import clinic.model.Gender;
import clinic.model.Patient;
import clinic.service.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demo / stress mode. N ArrivalGenerator producers -> bounded ArrivalBuffer -> ReceptionWorker (consumer, checks patients in)
 * -> one DoctorWorker per active doctor (blocks in wait() until its queue has someone). Uses the REAL services.
 */
public class Simulation {
    private static final String[] FIRST = {"Aarav", "Vivaan", "Diya", "Ananya", "Rohan", "Ishaan", "Kavya", "Meera", "Arjun", "Sanya", "Kabir", "Tara", "Neel", "Riya"};
    private static final String[] LAST = {"Sharma", "Verma", "Gill", "Singh", "Kaur", "Mehta", "Rao", "Khan", "Patel", "Nair", "Joshi", "Bedi"};

    private final PatientService patients; private final FrontDeskService desk; private final ConsultationService consult;
    private final DoctorService doctors; private final ThreadMonitor monitor;
    private final List<Thread> threads = new ArrayList<>();
    private ArrivalBuffer<PatientForm> buffer;
    private volatile boolean running;
    public final AtomicInteger produced = new AtomicInteger(), checkedIn = new AtomicInteger(), served = new AtomicInteger();
    private long arrivalMinMs = 1000, arrivalMaxMs = 3000, consultMinMs = 3000, consultMaxMs = 8000;

    public Simulation(PatientService p, FrontDeskService d, ConsultationService c, DoctorService docs, ThreadMonitor m) {
        patients = p; desk = d; consult = c; doctors = docs; monitor = m;
    }
    /** Faster timings for tests. */
    public void setTiming(long arrMin, long arrMax, long conMin, long conMax) { arrivalMinMs = arrMin; arrivalMaxMs = arrMax; consultMinMs = conMin; consultMaxMs = conMax; }
    public boolean isRunning() { return running; }
    public int bufferSize() { return buffer == null ? 0 : buffer.size(); }
    public int bufferCapacity() { return buffer == null ? 0 : buffer.capacity(); }

    public synchronized void start(int producers) {
        if (running) return;
        running = true; produced.set(0); checkedIn.set(0); served.set(0);
        monitor.clearTerminated();
        buffer = new ArrivalBuffer<>(5);
        for (int i = 1; i <= producers; i++) spawn(new Thread(this::produce, "arrival-" + i));
        spawn(new Thread(this::reception, "reception"));
        for (Doctor d : doctors.active()) spawn(new Thread(() -> doctorLoop(d.getId()), "doctor-" + d.getCode()));
        FileLogger.get().info("Simulation started with " + producers + " producers");
    }
    private void spawn(Thread t) { threads.add(t); monitor.register(t); t.start(); }

    /** Graceful shutdown: flag + interrupt, then join with a timeout. */
    public synchronized void stop() {
        if (!running) return;
        running = false;
        for (Thread t : threads) t.interrupt();
        for (Thread t : threads) { try { t.join(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
        threads.clear();
        FileLogger.get().info("Simulation stopped (arrived " + produced + ", served " + served + ")");
    }
    private long between(Random r, long a, long b) { return a + (long) (r.nextDouble() * Math.max(1, b - a)); }

    private void produce() {
        Random r = new Random();
        while (running) {
            try {
                Thread.sleep(between(r, arrivalMinMs, arrivalMaxMs));
                String name = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)];
                String phone = "9" + String.format("%09d", (long) (r.nextDouble() * 1_000_000_000L));
                buffer.put(new PatientForm(name, 1 + r.nextInt(85), r.nextBoolean() ? Gender.M : Gender.F, phone, "Mohali", ""));
                produced.incrementAndGet();
            } catch (InterruptedException e) { break; }
        }
    }
    private void reception() {
        Random r = new Random();
        while (running) {
            try {
                PatientForm f = buffer.take();
                List<Doctor> docs = doctors.active();
                if (docs.isEmpty()) continue;
                try {
                    Patient p = patients.register(f);
                    desk.walkIn(p.getId(), docs.get(r.nextInt(docs.size())).getId(), r.nextInt(100) < 8);   // ~8% emergencies
                    checkedIn.incrementAndGet();
                } catch (ClinicException e) { FileLogger.get().warn("simulation skipped arrival: " + e.getMessage()); }
            } catch (InterruptedException e) { break; }
        }
    }
    private void doctorLoop(int doctorId) {
        Random r = new Random();
        while (running) {
            Appointment a = null;
            try {
                a = desk.awaitAndStart(doctorId);               // WAITING while queue empty
                Thread.sleep(between(r, consultMinMs, consultMaxMs));   // TIMED_WAITING = consulting
                finish(a); a = null;
            } catch (InterruptedException e) {
                if (a != null) finish(a);                      // never leave a patient stuck IN_CONSULTATION
                break;
            } catch (ClinicException e) { FileLogger.get().warn("doctor worker: " + e.getMessage()); }
        }
    }
    private void finish(Appointment a) {
        try { consult.complete(a.getId(), "Simulated consultation", "Rest and fluids", "", null); served.incrementAndGet(); }
        catch (ClinicException e) { FileLogger.get().warn("simulation complete failed: " + e.getMessage()); }
    }
}
