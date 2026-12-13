package clinic;

import clinic.concurrent.*;
import clinic.dao.*;
import clinic.exception.ClinicException;
import clinic.exception.DataAccessException;
import clinic.io.*;
import clinic.service.*;

/** Wires every layer together by constructor injection and owns the background threads. */
public final class AppContext {
    public final AppConfig config;
    public final Session session = new Session();
    public final AuditService audit;
    public final DoctorService doctors;
    public final PatientService patients;
    public final SchedulerService scheduler;
    public final QueueManager queue;
    public final TokenGenerator tokens = new TokenGenerator();
    public final FrontDeskService frontDesk;
    public final BillingService billing;
    public final ConsultationService consultations;
    public final ReportService reports;
    public final AuthService auth;
    public final NotificationCenter notifications = new NotificationCenter();
    public final PatientCsvService csv;
    public final BackupService backup;
    public final ReportWriter reportWriter = new ReportWriter();
    public final ThreadMonitor monitor = new ThreadMonitor();
    public final Simulation simulation;
    public final String storageDescription;
    public final boolean persistent;
    private final AppointmentDao apptDao;
    private ReminderThread reminder;
    private AutoSaveThread autosave;

    private AppContext(AppConfig cfg) throws ClinicException {
        this.config = cfg;
        boolean jdbc = false; String desc;
        if (!"memory".equalsIgnoreCase(cfg.get("storage", "jdbc"))) {
            try { Db.init(cfg.props()); jdbc = true; }
            catch (DataAccessException e) {
                FileLogger.get().error("Database unavailable, falling back to in-memory storage", e);
                System.err.println("WARNING: database unavailable (" + e.getMessage() + ") - using in-memory demo storage");
            }
        }
        PatientDao pd; DoctorDao dd; AppointmentDao ad; ConsultationDao cd; UserDao ud;
        if (jdbc) {
            pd = new JdbcPatientDao(); dd = new JdbcDoctorDao(); ad = new JdbcAppointmentDao(); cd = new JdbcConsultationDao(); ud = new JdbcUserDao();
            desc = Db.describe() + " database";
        } else {
            MemAppointmentDao ma = new MemAppointmentDao();
            pd = new MemPatientDao(); dd = new MemDoctorDao(); ad = ma; cd = new MemConsultationDao(ma); ud = new MemUserDao();
            desc = "in-memory (not saved)";
        }
        this.persistent = jdbc; this.storageDescription = desc; this.apptDao = ad;

        audit = new AuditService(ud, session::username);
        doctors = new DoctorService(dd, audit);
        patients = new PatientService(pd, cd, audit);
        queue = new QueueManager(cfg.defaultConsultMinutes());
        scheduler = new SchedulerService(ad, doctors, patients, audit);
        frontDesk = new FrontDeskService(ad, queue, tokens, doctors, patients, audit, cfg);
        billing = new BillingService(cfg);
        consultations = new ConsultationService(cd, ad, queue, doctors, patients, billing, audit);
        reports = new ReportService(ad, cd, doctors);
        auth = new AuthService(ud);
        csv = new PatientCsvService(patients, ad, doctors);
        backup = new BackupService(csv, cfg);
        simulation = new Simulation(patients, frontDesk, consultations, doctors, monitor);

        doctors.load(); patients.load();
        auth.ensureDefaultAdmin();
        if (doctors.all().isEmpty() && cfg.getBool("demo.seed", true)) Seeder.seed(doctors, patients, ad, cd, auth);
        frontDesk.rebuild();                                   // queue + token counters from today's rows
    }
    public static AppContext create(AppConfig cfg) throws ClinicException { return new AppContext(cfg); }

    /** Daemon threads: reminders/aging and periodic backup. */
    public void startBackground() {
        reminder = new ReminderThread(scheduler, frontDesk, consultations, patients, doctors, notifications,
                config.getInt("reminder.intervalSeconds", 60) * 1000L, config.agingMinutes());
        autosave = new AutoSaveThread(backup, config.backupIntervalMinutes() * 60_000L);
        monitor.register(reminder); monitor.register(autosave);
        reminder.start(); autosave.start();
    }
    public Thread reminderThread() { return reminder; }
    public Thread autosaveThread() { return autosave; }

    /** Clean shutdown: stop simulation, interrupt + join background threads, flush the log. */
    public void shutdown() {
        simulation.stop();
        for (Thread t : new Thread[]{reminder, autosave}) {
            if (t == null) continue;
            if (t instanceof ReminderThread) ((ReminderThread) t).shutdown(); else ((AutoSaveThread) t).shutdown();
            try { t.join(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        FileLogger.get().info("Application shut down cleanly");
    }
}
